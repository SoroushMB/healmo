package db

import (
	"database/sql"
	_ "embed"
	"fmt"
	"os"
	"path/filepath"
	"strings"

	_ "modernc.org/sqlite"
)

//go:embed schema.sql
var schemaSQL string

//go:embed seed.sql
var seedSQL string

// OpenAndInit opens a SQLite connection at dbPath, configures WAL and foreign keys,
// applies the embedded schema (plus safe ALTER TABLE migrations), and runs the idempotent seed script.
func OpenAndInit(dbPath string) (*sql.DB, error) {
	if strings.TrimSpace(dbPath) == "" {
		return nil, fmt.Errorf("db path cannot be empty")
	}

	isMemory := dbPath == ":memory:" || strings.HasPrefix(dbPath, "file::memory:")
	if !isMemory {
		dir := filepath.Dir(dbPath)
		if dir != "" && dir != "." {
			if err := os.MkdirAll(dir, 0o755); err != nil {
				return nil, fmt.Errorf("create db directory %q: %w", dir, err)
			}
		}
	}

	dsn := buildDSN(dbPath, isMemory)
	conn, err := sql.Open("sqlite", dsn)
	if err != nil {
		return nil, fmt.Errorf("open sqlite %q: %w", dbPath, err)
	}

	// Single-connection pool prevents SQLITE_BUSY write contention and keeps
	// in-memory databases alive across queries.
	conn.SetMaxOpenConns(1)

	if err := conn.Ping(); err != nil {
		_ = conn.Close()
		return nil, fmt.Errorf("ping sqlite: %w", err)
	}

	if _, err := conn.Exec("PRAGMA foreign_keys = ON; PRAGMA busy_timeout = 5000;"); err != nil {
		_ = conn.Close()
		return nil, fmt.Errorf("configure sqlite pragmas: %w", err)
	}

	if !isMemory {
		if _, err := conn.Exec("PRAGMA journal_mode = WAL; PRAGMA synchronous = NORMAL;"); err != nil {
			_ = conn.Close()
			return nil, fmt.Errorf("enable WAL mode: %w", err)
		}
	}

	if err := MigrateAndSeed(conn); err != nil {
		_ = conn.Close()
		return nil, err
	}

	return conn, nil
}

// MigrateAndSeed safely upgrades pre-existing tables, executes the embedded schema,
// and applies the idempotent seed SQL statements.
func MigrateAndSeed(conn *sql.DB) error {
	if err := ensureUsersColumns(conn); err != nil {
		return fmt.Errorf("migrate existing users columns: %w", err)
	}
	if err := ensureWorkoutLogsColumns(conn); err != nil {
		return fmt.Errorf("migrate existing workout_logs columns: %w", err)
	}
	if _, err := conn.Exec(schemaSQL); err != nil {
		return fmt.Errorf("apply schema: %w", err)
	}
	if _, err := conn.Exec(seedSQL); err != nil {
		return fmt.Errorf("apply seed: %w", err)
	}
	return nil
}

type columnMigration struct {
	name string
	ddl  string
}

func ensureTableColumns(conn *sql.DB, tableName string, migrations []columnMigration) error {
	var found string
	err := conn.QueryRow(`SELECT name FROM sqlite_master WHERE type = 'table' AND name = ?`, tableName).Scan(&found)
	if err == sql.ErrNoRows {
		return nil
	}
	if err != nil {
		return fmt.Errorf("check %s table existence: %w", tableName, err)
	}

	rows, err := conn.Query(fmt.Sprintf(`PRAGMA table_info(%s)`, tableName))
	if err != nil {
		return fmt.Errorf("inspect %s table info: %w", tableName, err)
	}
	defer rows.Close()

	existingCols := make(map[string]struct{})
	for rows.Next() {
		var cid int
		var name, colType string
		var notNull, pk int
		var dflt sql.NullString
		if err := rows.Scan(&cid, &name, &colType, &notNull, &dflt, &pk); err != nil {
			return fmt.Errorf("scan %s column info: %w", tableName, err)
		}
		existingCols[strings.ToLower(name)] = struct{}{}
	}
	if err := rows.Err(); err != nil {
		return fmt.Errorf("iterate %s table info: %w", tableName, err)
	}

	for _, m := range migrations {
		if _, ok := existingCols[m.name]; ok {
			continue
		}
		if _, err := conn.Exec(m.ddl); err != nil {
			return fmt.Errorf("alter %s add %s: %w", tableName, m.name, err)
		}
	}

	return nil
}

// ensureUsersColumns runs safe ALTER TABLE migrations when opening an older healmo.db
// created before email OTP authentication, survey preferences, and user roles existed.
func ensureUsersColumns(conn *sql.DB) error {
	// Note: SQLite disallows inline UNIQUE on ALTER TABLE ADD COLUMN; uniqueness on email
	// is enforced by idx_users_email in schema.sql.
	migrations := []columnMigration{
		{name: "email", ddl: `ALTER TABLE users ADD COLUMN email TEXT`},
		{name: "role", ddl: `ALTER TABLE users ADD COLUMN role TEXT NOT NULL DEFAULT 'athlete'`},
		{name: "onboarding_completed", ddl: `ALTER TABLE users ADD COLUMN onboarding_completed INTEGER NOT NULL DEFAULT 0`},
		{name: "preferred_sports_json", ddl: `ALTER TABLE users ADD COLUMN preferred_sports_json TEXT NOT NULL DEFAULT '[]'`},
		{name: "goal", ddl: `ALTER TABLE users ADD COLUMN goal TEXT NOT NULL DEFAULT ''`},
		{name: "preferred_time", ddl: `ALTER TABLE users ADD COLUMN preferred_time TEXT NOT NULL DEFAULT ''`},
		{name: "level_label", ddl: `ALTER TABLE users ADD COLUMN level_label TEXT NOT NULL DEFAULT ''`},
		{name: "weekly_frequency", ddl: `ALTER TABLE users ADD COLUMN weekly_frequency INTEGER NOT NULL DEFAULT 2`},
	}
	return ensureTableColumns(conn, "users", migrations)
}

// ensureWorkoutLogsColumns runs safe ALTER TABLE migrations on older workout_logs tables
// to support workout training modes and linked clinical telemetry sessions.
func ensureWorkoutLogsColumns(conn *sql.DB) error {
	migrations := []columnMigration{
		{name: "training_mode", ddl: `ALTER TABLE workout_logs ADD COLUMN training_mode TEXT NOT NULL DEFAULT 'endurance_gps'`},
		{name: "telemetry_session_id", ddl: `ALTER TABLE workout_logs ADD COLUMN telemetry_session_id INTEGER`},
	}
	return ensureTableColumns(conn, "workout_logs", migrations)
}

func buildDSN(dbPath string, isMemory bool) string {
	sep := "?"
	if strings.Contains(dbPath, "?") {
		sep = "&"
	}
	if isMemory {
		return dbPath + sep + "_pragma=foreign_keys(1)&_pragma=busy_timeout(5000)"
	}
	return dbPath + sep + "_pragma=journal_mode(WAL)&_pragma=foreign_keys(1)&_pragma=busy_timeout(5000)&_pragma=synchronous(NORMAL)"
}
