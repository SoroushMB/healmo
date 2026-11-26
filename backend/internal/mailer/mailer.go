package mailer

import (
	"bytes"
	"context"
	"encoding/base64"
	"fmt"
	"html/template"
	"log/slog"
	"mime"
	"net"
	"net/mail"
	"net/smtp"
	"os"
	"strings"
	"time"
)

const (
	DeliveryModePreview = "preview"
	DeliveryModeSMTP    = "smtp"
	DefaultOTPSubject   = "کد تایید ورود به هیلمو"
)

type Config struct {
	Host string
	Port string
	User string
	Pass string
	From string
}

// LoadConfigFromEnv loads optional SMTP settings from environment variables.
// When SMTP_HOST is empty, Mailer automatically runs in local preview mode.
func LoadConfigFromEnv() Config {
	return Config{
		Host: strings.TrimSpace(os.Getenv("SMTP_HOST")),
		Port: strings.TrimSpace(os.Getenv("SMTP_PORT")),
		User: strings.TrimSpace(os.Getenv("SMTP_USER")),
		Pass: strings.TrimSpace(os.Getenv("SMTP_PASS")),
		From: strings.TrimSpace(os.Getenv("SMTP_FROM")),
	}
}

type SendResult struct {
	Subject      string
	HTMLBody     string
	DeliveryMode string
}

type SendMailFunc func(addr string, a smtp.Auth, from string, to []string, msg []byte) error

type Mailer struct {
	cfg      Config
	logger   *slog.Logger
	tmpl     *template.Template
	sendMail SendMailFunc
}

type otpTemplateData struct {
	Subject        string
	RecipientEmail string
	OTPCode        string
}

var otpEmailTemplate = template.Must(template.New("otp_email").Parse(`<!DOCTYPE html>
<html dir="rtl" lang="fa">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0" />
  <title>{{.Subject}}</title>
</head>
<body dir="rtl" style="margin:0;padding:0;background-color:#F3F6FB;font-family:Tahoma,'Segoe UI',Arial,sans-serif;color:#0F172A;direction:rtl;">
  <div dir="rtl" style="display:none;max-height:0;overflow:hidden;opacity:0;mso-hide:all;">
    کد ۴ رقمی ورود به حساب کاربری شما در هیلمو (معتبر تا ۱۰ دقیقه).
  </div>
  <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" width="100%" style="width:100%;background-color:#F3F6FB;border-collapse:collapse;direction:rtl;">
    <tr>
      <td dir="rtl" align="center" style="padding:28px 16px;direction:rtl;">
        <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" width="560" style="width:100%;max-width:560px;background-color:#FFFFFF;border-radius:20px;overflow:hidden;border:1px solid #E2E8F0;border-collapse:separate;direction:rtl;">
          <tr>
            <td dir="rtl" style="background-color:#0066FF;padding:22px 24px;direction:rtl;text-align:right;">
              <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" width="100%" style="width:100%;border-collapse:collapse;direction:rtl;">
                <tr>
                  <td dir="rtl" valign="middle" style="text-align:right;direction:rtl;">
                    <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" style="border-collapse:collapse;direction:rtl;">
                      <tr>
                        <td valign="middle" style="padding-left:12px;">
                          <div style="width:42px;height:42px;background-color:#FFFFFF;border-radius:12px;text-align:center;line-height:42px;padding:6px;box-sizing:border-box;">
                            <svg width="30" height="30" viewBox="0 0 64 64" fill="none" xmlns="http://www.w3.org/2000/svg" role="img" aria-label="Healmo">
                              <path d="M12 10C12 7.79086 13.7909 6 16 6H21.5C23.5 6 24.8 7.3 25.4 9.5C27.2 16.5 29.8 25.5 32.8 25.5C34.7 25.5 35.8 23.8 36.2 21.2V10C36.2 7.79086 37.9909 6 40.2 6H48C50.2091 6 52 7.79086 52 10V54C52 56.2091 50.2091 58 48 58H44.2C41.8 58 40.4 56.7 39.4 53.8C36.7 45.8 33.7 37.8 30.8 37.8C29.0 37.8 28.0 39.2 27.6 41.8V54C27.6 56.2091 25.8091 58 23.6 58H16C13.7909 58 12 56.2091 12 54V10Z" fill="#0066FF"/>
                            </svg>
                          </div>
                        </td>
                        <td dir="rtl" valign="middle" style="text-align:right;direction:rtl;">
                          <div style="font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:20px;font-weight:700;color:#FFFFFF;line-height:1.4;">
                            هیلمو | <span dir="ltr" style="display:inline-block;unicode-bidi:isolate;">Healmo</span>
                          </div>
                          <div style="font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:12px;color:#DBEAFE;line-height:1.6;">
                            هماهنگی ورزش، رزرو زمین و باشگاه‌های شهری
                          </div>
                        </td>
                      </tr>
                    </table>
                  </td>
                  <td dir="rtl" valign="middle" align="left" style="text-align:left;direction:rtl;">
                    <span style="display:inline-block;background-color:#C7F636;color:#0B1324;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:11px;font-weight:700;padding:6px 12px;border-radius:999px;white-space:nowrap;">
                      ورود امن با کد یک‌بارمصرف
                    </span>
                  </td>
                </tr>
              </table>
            </td>
          </tr>
          <tr>
            <td dir="rtl" style="height:4px;background-color:#C7F636;font-size:0;line-height:0;">&nbsp;</td>
          </tr>
          <tr>
            <td dir="rtl" style="padding:28px 24px 20px 24px;text-align:right;direction:rtl;">
              <h1 style="margin:0 0 12px 0;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:18px;font-weight:700;color:#0F172A;line-height:1.6;">
                سلام،
              </h1>
              <p style="margin:0 0 22px 0;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:14px;color:#334155;line-height:1.9;">
                برای ورود به حساب کاربری خود در هیلمو، کد ۴ رقمی زیر را در صفحه تایید وارد کنید:
              </p>
              <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" width="100%" style="width:100%;border-collapse:collapse;margin:0 0 22px 0;">
                <tr>
                  <td align="center" style="background-color:#0B1324;border:2px solid #0066FF;border-radius:16px;padding:22px 16px;text-align:center;">
                    <div dir="rtl" style="font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:12px;color:#CBD5E1;margin:0 0 10px 0;line-height:1.6;">
                      کد تایید حساب هیلمو
                    </div>
                    <div dir="ltr" style="display:inline-block;unicode-bidi:isolate;font-family:'Courier New',Consolas,monospace;font-size:38px;font-weight:700;color:#C7F636;letter-spacing:10px;line-height:1.2;padding:6px 18px;background-color:#13203B;border-radius:12px;border:1px solid #1E3A8A;">
                      {{.OTPCode}}
                    </div>
                  </td>
                </tr>
              </table>
              <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" width="100%" style="width:100%;border-collapse:collapse;margin:0 0 16px 0;direction:rtl;">
                <tr>
                  <td dir="rtl" style="background-color:#EFF6FF;border-right:4px solid #0066FF;border-radius:10px;padding:12px 14px;text-align:right;direction:rtl;">
                    <p style="margin:0;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:13px;color:#1E3A8A;line-height:1.8;">
                      این کد تا ۱۰ دقیقه معتبر است و تنها برای یک بار ورود کاربرد دارد.
                    </p>
                  </td>
                </tr>
              </table>
              <table role="presentation" dir="rtl" cellpadding="0" cellspacing="0" border="0" width="100%" style="width:100%;border-collapse:collapse;direction:rtl;">
                <tr>
                  <td dir="rtl" style="background-color:#F8FAFC;border:1px solid #E2E8F0;border-radius:10px;padding:12px 14px;text-align:right;direction:rtl;">
                    <p style="margin:0;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:12px;color:#475569;line-height:1.85;">
                      نکته امنیتی: این کد را در اختیار دیگران قرار ندهید. اگر شما درخواست ورود ثبت نکرده‌اید، این ایمیل را نادیده بگیرید.
                    </p>
                  </td>
                </tr>
              </table>
            </td>
          </tr>
          <tr>
            <td dir="rtl" style="padding:16px 24px 22px 24px;border-top:1px solid #E2E8F0;background-color:#F8FAFC;text-align:right;direction:rtl;">
              <p style="margin:0 0 6px 0;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:12px;color:#64748B;line-height:1.8;">
                ارسال‌شده برای <bdi dir="ltr" style="color:#0F172A;font-weight:700;unicode-bidi:isolate;">{{.RecipientEmail}}</bdi>
              </p>
              <p style="margin:0;font-family:Tahoma,'Segoe UI',Arial,sans-serif;font-size:11px;color:#94A3B8;line-height:1.7;">
                هیلمو • لطفاً به این ایمیل پاسخ ندهید.
              </p>
            </td>
          </tr>
        </table>
      </td>
    </tr>
  </table>
</body>
</html>`))

func New(cfg Config, logger *slog.Logger) *Mailer {
	if logger == nil {
		logger = slog.Default()
	}
	if strings.TrimSpace(cfg.Host) != "" && strings.TrimSpace(cfg.Port) == "" {
		cfg.Port = "587"
	}
	if strings.TrimSpace(cfg.From) == "" {
		if strings.TrimSpace(cfg.User) != "" && strings.Contains(cfg.User, "@") {
			cfg.From = strings.TrimSpace(cfg.User)
		} else {
			cfg.From = "no-reply@healmo.ir"
		}
	}
	return &Mailer{
		cfg:      cfg,
		logger:   logger,
		tmpl:     otpEmailTemplate,
		sendMail: smtp.SendMail,
	}
}

func (m *Mailer) SetSendMailFunc(fn SendMailFunc) {
	if fn != nil {
		m.sendMail = fn
	}
}

func (m *Mailer) DeliveryMode() string {
	if strings.TrimSpace(m.cfg.Host) == "" {
		return DeliveryModePreview
	}
	return DeliveryModeSMTP
}

func (m *Mailer) RenderOTPEmail(recipientEmail, otpCode string) (string, string, error) {
	var buf bytes.Buffer
	data := otpTemplateData{
		Subject:        DefaultOTPSubject,
		RecipientEmail: recipientEmail,
		OTPCode:        otpCode,
	}
	if err := m.tmpl.Execute(&buf, data); err != nil {
		return "", "", fmt.Errorf("render otp html email: %w", err)
	}
	return DefaultOTPSubject, buf.String(), nil
}

func (m *Mailer) SendOTP(ctx context.Context, recipientEmail, otpCode string) (SendResult, error) {
	subject, htmlBody, err := m.RenderOTPEmail(recipientEmail, otpCode)
	if err != nil {
		return SendResult{}, err
	}

	mode := m.DeliveryMode()
	if mode == DeliveryModePreview {
		m.logger.Info("otp email rendered in preview mode", "recipient", recipientEmail)
		return SendResult{
			Subject:      subject,
			HTMLBody:     htmlBody,
			DeliveryMode: DeliveryModePreview,
		}, nil
	}

	if err := ctx.Err(); err != nil {
		return SendResult{}, err
	}

	addr := net.JoinHostPort(m.cfg.Host, m.cfg.Port)
	var auth smtp.Auth
	if m.cfg.User != "" || m.cfg.Pass != "" {
		auth = smtp.PlainAuth("", m.cfg.User, m.cfg.Pass, m.cfg.Host)
	}

	envelopeFrom := extractEnvelopeAddress(m.cfg.From)
	rawMsg := buildMIMEMessage(m.cfg.From, recipientEmail, subject, htmlBody)

	if err := m.sendMail(addr, auth, envelopeFrom, []string{recipientEmail}, rawMsg); err != nil {
		return SendResult{}, fmt.Errorf("send smtp otp email: %w", err)
	}

	m.logger.Info("otp email sent via smtp", "recipient", recipientEmail, "smtp_host", m.cfg.Host)
	return SendResult{
		Subject:      subject,
		HTMLBody:     htmlBody,
		DeliveryMode: DeliveryModeSMTP,
	}, nil
}

func extractEnvelopeAddress(from string) string {
	addr, err := mail.ParseAddress(from)
	if err == nil && addr.Address != "" {
		return addr.Address
	}
	return strings.TrimSpace(from)
}

func buildMIMEMessage(from, to, subject, htmlBody string) []byte {
	encodedSubject := mime.BEncoding.Encode("UTF-8", subject)
	encodedBody := wrapBase64(base64.StdEncoding.EncodeToString([]byte(htmlBody)), 76)

	var b strings.Builder
	b.WriteString("From: " + from + "\r\n")
	b.WriteString("To: " + to + "\r\n")
	b.WriteString("Subject: " + encodedSubject + "\r\n")
	b.WriteString("Date: " + time.Now().UTC().Format(time.RFC1123Z) + "\r\n")
	b.WriteString("MIME-Version: 1.0\r\n")
	b.WriteString("Content-Type: text/html; charset=\"UTF-8\"\r\n")
	b.WriteString("Content-Transfer-Encoding: base64\r\n")
	b.WriteString("\r\n")
	b.WriteString(encodedBody)
	return []byte(b.String())
}

func wrapBase64(encoded string, lineLen int) string {
	var b strings.Builder
	for i := 0; i < len(encoded); i += lineLen {
		end := i + lineLen
		if end > len(encoded) {
			end = len(encoded)
		}
		b.WriteString(encoded[i:end])
		b.WriteString("\r\n")
	}
	return b.String()
}
