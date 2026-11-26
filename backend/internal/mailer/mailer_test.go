package mailer_test

import (
	"context"
	"encoding/base64"
	"io"
	"log/slog"
	"net/smtp"
	"strings"
	"testing"

	"healmo-backend/internal/mailer"
)

func TestRenderAndPreviewOTPEmail(t *testing.T) {
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	m := mailer.New(mailer.Config{}, logger)

	if m.DeliveryMode() != mailer.DeliveryModePreview {
		t.Fatalf("expected preview delivery mode when SMTP_HOST is empty, got %q", m.DeliveryMode())
	}

	res, err := m.SendOTP(context.Background(), "arman@healmo.ir", "4829")
	if err != nil {
		t.Fatalf("SendOTP preview failed: %v", err)
	}
	if res.DeliveryMode != mailer.DeliveryModePreview {
		t.Fatalf("expected preview delivery mode, got %q", res.DeliveryMode)
	}
	if res.Subject != mailer.DefaultOTPSubject {
		t.Fatalf("unexpected subject: %q", res.Subject)
	}

	requiredSnippets := []string{
		`dir="rtl"`,
		`lang="fa"`,
		`#0066FF`,
		`#C7F636`,
		`<svg`,
		`هیلمو`,
		`Healmo`,
		`dir="ltr"`,
		`4829`,
		`۱۰ دقیقه`,
		`arman@healmo.ir`,
	}
	for _, snippet := range requiredSnippets {
		if !strings.Contains(res.HTMLBody, snippet) {
			t.Fatalf("expected HTML email to contain %q", snippet)
		}
	}

	if strings.ContainsRune(res.HTMLBody, '\u064a') || strings.ContainsRune(res.HTMLBody, '\u0643') {
		t.Fatal("HTML email must not contain Arabic ي or ك characters")
	}
	if strings.ContainsRune(res.Subject, '\u064a') || strings.ContainsRune(res.Subject, '\u0643') {
		t.Fatal("email subject must not contain Arabic ي or ك characters")
	}
}

func TestHTMLEscapingInOTPEmail(t *testing.T) {
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	m := mailer.New(mailer.Config{}, logger)

	_, htmlBody, err := m.RenderOTPEmail(`bad+<script>alert(1)</script>@example.com`, "1234")
	if err != nil {
		t.Fatalf("RenderOTPEmail failed: %v", err)
	}
	if strings.Contains(htmlBody, "<script>alert(1)</script>") {
		t.Fatal("expected recipient email to be HTML-escaped in template")
	}
}

func TestSMTPDeliveryMode(t *testing.T) {
	logger := slog.New(slog.NewTextHandler(io.Discard, nil))
	m := mailer.New(mailer.Config{
		Host: "smtp.example.com",
		Port: "587",
		User: "noreply@healmo.ir",
		Pass: "secret-pass",
		From: "Healmo <noreply@healmo.ir>",
	}, logger)

	if m.DeliveryMode() != mailer.DeliveryModeSMTP {
		t.Fatalf("expected smtp delivery mode, got %q", m.DeliveryMode())
	}

	var capturedAddr, capturedFrom string
	var capturedTo []string
	var capturedMsg string
	m.SetSendMailFunc(func(addr string, a smtp.Auth, from string, to []string, msg []byte) error {
		capturedAddr = addr
		capturedFrom = from
		capturedTo = to
		capturedMsg = string(msg)
		return nil
	})

	res, err := m.SendOTP(context.Background(), "user@example.com", "9051")
	if err != nil {
		t.Fatalf("SendOTP smtp failed: %v", err)
	}
	if res.DeliveryMode != mailer.DeliveryModeSMTP {
		t.Fatalf("expected smtp mode in result, got %q", res.DeliveryMode)
	}
	if capturedAddr != "smtp.example.com:587" {
		t.Fatalf("unexpected smtp addr: %q", capturedAddr)
	}
	if capturedFrom != "noreply@healmo.ir" {
		t.Fatalf("unexpected envelope from: %q", capturedFrom)
	}
	if len(capturedTo) != 1 || capturedTo[0] != "user@example.com" {
		t.Fatalf("unexpected recipients: %+v", capturedTo)
	}
	if !strings.Contains(capturedMsg, `Content-Type: text/html; charset="UTF-8"`) {
		t.Fatalf("expected UTF-8 HTML Content-Type header in MIME message:\n%s", capturedMsg)
	}

	parts := strings.SplitN(capturedMsg, "\r\n\r\n", 2)
	if len(parts) != 2 {
		t.Fatalf("expected MIME headers and body separated by blank line")
	}
	decoded, err := base64.StdEncoding.DecodeString(strings.ReplaceAll(parts[1], "\r\n", ""))
	if err != nil {
		t.Fatalf("decode base64 MIME body: %v", err)
	}
	if !strings.Contains(string(decoded), "9051") {
		t.Fatal("decoded MIME HTML body missing OTP code")
	}
}
