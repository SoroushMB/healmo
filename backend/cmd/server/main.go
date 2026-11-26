package main

import (
	"context"
	"errors"
	"log/slog"
	"net/http"
	"os"
	"os/signal"
	"strings"
	"syscall"
	"time"

	"healmo-backend/internal/db"
	"healmo-backend/internal/handlers"
	"healmo-backend/internal/mailer"
	"healmo-backend/internal/repository"
)

func main() {
	logger := slog.New(slog.NewTextHandler(os.Stdout, &slog.HandlerOptions{
		Level: slog.LevelInfo,
	}))

	port := getEnv("PORT", "8080")
	dbPath := getEnv("DB_PATH", "./data/healmo.db")
	corsOrigins := splitCSV(getEnv("CORS_ORIGINS", "http://localhost:3000,http://127.0.0.1:3000"))
	smtpCfg := mailer.LoadConfigFromEnv()

	conn, err := db.OpenAndInit(dbPath)
	if err != nil {
		logger.Error("failed to initialize sqlite database", "db_path", dbPath, "error", err)
		os.Exit(1)
	}
	defer func() {
		if closeErr := conn.Close(); closeErr != nil {
			logger.Error("failed to close database connection", "error", closeErr)
		}
	}()

	mail := mailer.New(smtpCfg, logger)
	repo := repository.New(conn)
	h := handlers.New(repo, mail, logger)

	addr := ":" + strings.TrimPrefix(port, ":")
	srv := &http.Server{
		Addr:              addr,
		Handler:           h.Routes(corsOrigins),
		ReadHeaderTimeout: 5 * time.Second,
		ReadTimeout:       15 * time.Second,
		WriteTimeout:      15 * time.Second,
		IdleTimeout:       60 * time.Second,
	}

	ctx, stop := signal.NotifyContext(context.Background(), syscall.SIGINT, syscall.SIGTERM)
	defer stop()

	go func() {
		logger.Info("healmo-backend server listening", "addr", addr, "db_path", dbPath, "mail_mode", mail.DeliveryMode())
		if err := srv.ListenAndServe(); err != nil && !errors.Is(err, http.ErrServerClosed) {
			logger.Error("http server error", "error", err)
			stop()
		}
	}()

	<-ctx.Done()
	logger.Info("shutting down healmo-backend server")

	shutdownCtx, cancel := context.WithTimeout(context.Background(), 10*time.Second)
	defer cancel()

	if err := srv.Shutdown(shutdownCtx); err != nil {
		logger.Error("graceful shutdown failed", "error", err)
		os.Exit(1)
	}

	logger.Info("healmo-backend server stopped cleanly")
}

func getEnv(key, fallback string) string {
	val := strings.TrimSpace(os.Getenv(key))
	if val == "" {
		return fallback
	}
	return val
}

func splitCSV(raw string) []string {
	parts := strings.Split(raw, ",")
	out := make([]string, 0, len(parts))
	for _, p := range parts {
		if trimmed := strings.TrimSpace(p); trimmed != "" {
			out = append(out, trimmed)
		}
	}
	return out
}
