.PHONY: run build test tidy db-init db-verify clean

APP_NAME := healmo-backend
DB_PATH := ./data/healmo.db

run:
	PORT=8080 DB_PATH=$(DB_PATH) go run ./cmd/server

build:
	go build -o bin/healmo-server ./cmd/server

test:
	go test -v -race ./...

tidy:
	go mod tidy

db-init:
	mkdir -p ./data
	rm -f $(DB_PATH) $(DB_PATH)-wal $(DB_PATH)-shm
	sqlite3 $(DB_PATH) < ./internal/db/schema.sql
	sqlite3 $(DB_PATH) < ./internal/db/seed.sql
	sqlite3 $(DB_PATH) < ./internal/db/seed.sql

db-verify:
	sqlite3 $(DB_PATH) "SELECT 'users', COUNT(*) FROM users UNION ALL SELECT 'badges', COUNT(*) FROM badges UNION ALL SELECT 'activities', COUNT(*) FROM activities UNION ALL SELECT 'venues', COUNT(*) FROM venues UNION ALL SELECT 'clubs', COUNT(*) FROM clubs UNION ALL SELECT 'standings', COUNT(*) FROM standings UNION ALL SELECT 'notifications', COUNT(*) FROM notifications UNION ALL SELECT 'otp_codes', COUNT(*) FROM otp_codes UNION ALL SELECT 'sessions', COUNT(*) FROM sessions UNION ALL SELECT 'email_outbox', COUNT(*) FROM email_outbox;"

clean:
	rm -rf bin
