package repository

import (
	"context"
	"database/sql"
	"encoding/json"
	"errors"
	"fmt"
	"math"
	"sort"
	"strconv"
	"strings"
	"time"

	"healmo-backend/internal/models"
)

var persianMonths = [...]string{
	"",
	"فروردین",
	"اردیبهشت",
	"خرداد",
	"تیر",
	"مرداد",
	"شهریور",
	"مهر",
	"آبان",
	"آذر",
	"دی",
	"بهمن",
	"اسفند",
}

var sportPalette = []string{
	"#A3E635",
	"#38BDF8",
	"#F97316",
	"#8B5CF6",
	"#EC4899",
	"#14B8A6",
}

// JalaliDateLabel converts a UTC/local time.Time to a short Persian Jalali date label like "۶ آذر".
func JalaliDateLabel(t time.Time) string {
	_, jm, jd := toJalali(t.Year(), int(t.Month()), t.Day())
	if jm < 1 || jm > 12 {
		return ToPersianDigits(t.Format("01/02"))
	}
	return ToPersianDigits(strconv.Itoa(jd)) + " " + persianMonths[jm]
}

func toJalali(gy, gm, gd int) (int, int, int) {
	gdm := [12]int{0, 31, 59, 90, 120, 151, 181, 212, 243, 273, 304, 334}
	gy2 := gy
	if gm > 2 {
		gy2++
	}
	days := 355666 + (365 * gy) + ((gy2 + 3) / 4) - ((gy2 + 99) / 100) + ((gy2 + 399) / 400) + gd + gdm[gm-1]
	jy := -1595 + (33 * (days / 12053))
	days %= 12053
	jy += 4 * (days / 1461)
	days %= 1461
	if days > 365 {
		jy += (days - 1) / 365
		days = (days - 1) % 365
	}
	var jm, jd int
	if days < 186 {
		jm = 1 + (days / 31)
		jd = 1 + (days % 31)
	} else {
		jm = 7 + ((days - 186) / 30)
		jd = 1 + ((days - 186) % 30)
	}
	return jy, jm, jd
}

// ComputeBMI returns BMI rounded to 1 decimal place and its Persian clinical category.
func ComputeBMI(weightKG, heightCM float64) (float64, string) {
	if heightCM <= 0 || weightKG <= 0 {
		return 0, "نامشخص"
	}
	hm := heightCM / 100.0
	bmi := math.Round((weightKG/(hm*hm))*10) / 10
	switch {
	case bmi < 18.5:
		return bmi, "کمبود وزن"
	case bmi < 25.0:
		return bmi, "نرمال"
	case bmi < 30.0:
		return bmi, "اضافه‌وزن"
	default:
		return bmi, "چاقی"
	}
}

// ComputeBMR calculates Basal Metabolic Rate via the Mifflin-St Jeor equation.
func ComputeBMR(weightKG, heightCM float64, age int, gender string) int {
	if weightKG <= 0 || heightCM <= 0 || age <= 0 {
		return 0
	}
	base := 10*weightKG + 6.25*heightCM - 5*float64(age)
	g := strings.ToLower(NormalizePersian(gender))
	if strings.Contains(g, "زن") || strings.Contains(g, "خانم") || g == "female" || g == "f" {
		base -= 161
	} else {
		base += 5
	}
	return int(math.Round(base))
}

// ComputeMaxHR returns configuredMaxHR when positive, otherwise Tanaka's 208 - 0.7 * age.
func ComputeMaxHR(age, configuredMaxHR int) int {
	if configuredMaxHR > 0 {
		return configuredMaxHR
	}
	if age <= 0 {
		age = 28
	}
	return int(math.Round(208.0 - 0.7*float64(age)))
}

// ComputeKarvonenZones calculates the 5 Karvonen heart-rate reserve training zones.
func ComputeKarvonenZones(restingHR, maxHR int) []models.HRZoneBand {
	if restingHR <= 0 {
		restingHR = 62
	}
	if maxHR <= restingHR+20 {
		maxHR = restingHR + 120
	}
	hrr := float64(maxHR - restingHR)
	pct := func(p float64) int {
		return restingHR + int(math.Round(hrr*p))
	}

	z1Min, z1Max := pct(0.50), pct(0.60)
	z2Min, z2Max := z1Max+1, pct(0.70)
	z3Min, z3Max := z2Max+1, pct(0.80)
	z4Min, z4Max := z3Max+1, pct(0.90)
	z5Min, z5Max := z4Max+1, maxHR
	if z5Min > z5Max {
		z5Min = z5Max
	}

	return []models.HRZoneBand{
		{Zone: "Z1", Label: "ریکاوری", MinBPM: z1Min, MaxBPM: z1Max, ColorHex: "#38BDF8"},
		{Zone: "Z2", Label: "چربی‌سوزی هوازی", MinBPM: z2Min, MaxBPM: z2Max, ColorHex: "#22C55E"},
		{Zone: "Z3", Label: "استقامت هوازی", MinBPM: z3Min, MaxBPM: z3Max, ColorHex: "#EAB308"},
		{Zone: "Z4", Label: "آستانه بی‌هوازی", MinBPM: z4Min, MaxBPM: z4Max, ColorHex: "#F97316"},
		{Zone: "Z5", Label: "حداکثر توان", MinBPM: z5Min, MaxBPM: z5Max, ColorHex: "#EF4444"},
	}
}

// ComputeReadiness computes a 0-100 readiness score with a Persian status label and actionable advice.
func ComputeReadiness(
	sleepHours float64,
	sleepQuality, sorenessLevel, stressLevel, moodLevel, waterML, stepsCount, waterGoalML, stepsGoal int,
) (int, string, string) {
	if waterGoalML <= 0 {
		waterGoalML = 2500
	}
	if stepsGoal <= 0 {
		stepsGoal = 10000
	}

	var sleepDurPts float64
	switch {
	case sleepHours >= 8.0:
		sleepDurPts = 28.0
	case sleepHours >= 7.0:
		sleepDurPts = 24.0 + (sleepHours-7.0)*4.0
	case sleepHours > 3.0:
		sleepDurPts = ((sleepHours - 3.0) / 4.0) * 24.0
	default:
		sleepDurPts = 0
	}

	sq := clampInt(sleepQuality, 1, 5)
	sore := clampInt(sorenessLevel, 1, 5)
	stress := clampInt(stressLevel, 1, 5)
	mood := clampInt(moodLevel, 1, 5)

	sleepQualPts := (float64(sq) / 5.0) * 18.0
	sorenessPts := (float64(6-sore) / 5.0) * 16.0
	stressPts := (float64(6-stress) / 5.0) * 14.0
	moodPts := (float64(mood) / 5.0) * 12.0

	waterRatio := math.Min(1.0, math.Max(0, float64(waterML))/float64(waterGoalML))
	stepsRatio := math.Min(1.0, math.Max(0, float64(stepsCount))/float64(stepsGoal))
	waterPts := waterRatio * 7.0
	stepsPts := stepsRatio * 5.0

	score := int(math.Round(sleepDurPts + sleepQualPts + sorenessPts + stressPts + moodPts + waterPts + stepsPts))
	score = clampInt(score, 0, 100)

	switch {
	case score >= 85:
		return score, "آمادگی عالی", "بدن شما در اوج ریکاوری است؛ امروز بهترین زمان برای تمرینات پرفشار، تاباتا یا ثبت رکورد جدید است."
	case score >= 70:
		return score, "آمادگی خوب", "سطح انرژی و ریکاوری مناسب است؛ تمرین هوازی متوسط، پدل یا جلسه تکنیکی پیشنهاد می‌شود."
	case score >= 50:
		return score, "نیاز به ریکاوری سبک", "خستگی عضلانی یا کمبود خواب دیده می‌شود؛ شدت تمرین را کنترل کرده و آب کافی بنوشید."
	default:
		return score, "اولویت با استراحت", "امروز را به ریکاوری فعال، یوگا، حرکات کششی و خواب عمیق اختصاص دهید."
	}
}

// EstimateCaloriesMET estimates burned kilocalories using sport-specific MET, body weight, duration, and RPE.
func EstimateCaloriesMET(sport string, durationSec int, weightKG float64, rpe int) int {
	if durationSec <= 0 {
		return 0
	}
	if weightKG <= 0 {
		weightKG = 74.5
	}
	if rpe <= 0 {
		rpe = 6
	}
	rpe = clampInt(rpe, 1, 10)

	s := strings.ToLower(NormalizePersian(sport))
	met := 6.5
	switch {
	case containsAny(s, "تاباتا", "hiit", "اینتروال", "کراس"):
		met = 10.5
	case containsAny(s, "دویدن", "رانینگ", "دومیدانی", "دوومیدانی"):
		met = 9.8
	case containsAny(s, "کوهنوردی", "تریل", "کوه"):
		met = 8.5
	case containsAny(s, "فوتسال", "فوتبال", "بسکتبال"):
		met = 8.5
	case containsAny(s, "دوچرخه", "سایکلینگ"):
		met = 8.0
	case containsAny(s, "پدل", "تنیس", "اسکواش", "بدمینتون"):
		met = 7.2
	case containsAny(s, "یوگا", "پیلاتس", "ریکاوری", "موبیلیتی", "کششی"):
		met = 3.2
	}

	rpeFactor := 0.8 + float64(rpe)*0.05
	kcal := int(math.Round(met * weightKG * (float64(durationSec) / 3600.0) * rpeFactor))
	if kcal < 1 {
		return 1
	}
	return kcal
}

// SynthesizeHRZones distributes workout minutes across the user's 5 Karvonen HR zones.
func SynthesizeHRZones(restingHR, maxHR, durationSec, rpe int, workoutType string) []models.HRZoneBand {
	zones := ComputeKarvonenZones(restingHR, maxHR)
	totalMin := int(math.Round(float64(durationSec) / 60.0))
	if totalMin < 1 {
		totalMin = 1
	}
	rpe = clampInt(rpe, 1, 10)

	var weights [5]int
	switch {
	case workoutType == "recovery" || rpe <= 4:
		weights = [5]int{45, 38, 13, 4, 0}
	case workoutType == "tabata_hiit" || rpe >= 8:
		weights = [5]int{10, 15, 25, 32, 18}
	default:
		weights = [5]int{12, 28, 36, 18, 6}
	}

	assignedMin := 0
	maxIdx := 0
	for i := range zones {
		zones[i].Percent = weights[i]
		m := int(math.Round(float64(totalMin*weights[i]) / 100.0))
		zones[i].Minutes = m
		assignedMin += m
		if weights[i] > weights[maxIdx] {
			maxIdx = i
		}
	}
	if diff := totalMin - assignedMin; diff != 0 {
		zones[maxIdx].Minutes += diff
		if zones[maxIdx].Minutes < 0 {
			zones[maxIdx].Minutes = 0
		}
	}
	return zones
}

// SynthesizeSplits generates per-km, cycle, or phase splits when a workout does not supply explicit splits.
func SynthesizeSplits(
	durationSec int,
	distanceKM float64,
	elevationGainM, avgPaceSec, avgHR int,
	tabataCfg *models.TabataConfig,
) []models.WorkoutSplit {
	if durationSec <= 0 {
		return []models.WorkoutSplit{}
	}
	if avgHR <= 0 {
		avgHR = 142
	}

	if distanceKM >= 0.5 {
		if avgPaceSec <= 0 {
			avgPaceSec = int(math.Round(float64(durationSec) / distanceKM))
		}
		count := int(math.Ceil(distanceKM))
		if count < 1 {
			count = 1
		}
		if count > 50 {
			count = 50
		}
		splits := make([]models.WorkoutSplit, 0, count)
		remDist := distanceKM
		remDur := durationSec
		remElev := elevationGainM
		for i := 1; i <= count; i++ {
			segDist := 1.0
			if i == count {
				segDist = math.Round(remDist*100) / 100
				if segDist <= 0 {
					segDist = 0.5
				}
			} else {
				remDist -= 1.0
			}

			paceOffset := ((i % 3) - 1) * 4
			segPace := avgPaceSec + paceOffset
			if segPace < 120 {
				segPace = avgPaceSec
			}

			var segDur int
			if i == count {
				segDur = remDur
				if segDur <= 0 {
					segDur = int(math.Round(float64(segPace) * segDist))
				}
			} else {
				segDur = int(math.Round(float64(segPace) * segDist))
				if segDur >= remDur {
					segDur = maxInt(30, remDur/(count-i+1))
				}
				remDur -= segDur
			}

			segElev := 0
			if elevationGainM > 0 {
				if i == count {
					segElev = remElev
				} else {
					segElev = elevationGainM / count
					remElev -= segElev
				}
			}

			hrWave := ((i % 4) - 1) * 3
			splits = append(splits, models.WorkoutSplit{
				SplitIndex:   i,
				Label:        "کیلومتر " + ToPersianDigits(strconv.Itoa(i)),
				DistanceKM:   math.Round(segDist*100) / 100,
				DurationSec:  segDur,
				PaceSecPerKM: int(math.Round(float64(segDur) / math.Max(0.1, segDist))),
				AvgHR:        clampInt(avgHR+hrWave, 75, 205),
				ElevDiffM:    segElev,
			})
		}
		return splits
	}

	if tabataCfg != nil && tabataCfg.Cycles > 0 {
		cycles := clampInt(tabataCfg.Cycles, 1, 12)
		perCycle := durationSec / cycles
		rem := durationSec - perCycle*cycles
		splits := make([]models.WorkoutSplit, 0, cycles)
		for i := 1; i <= cycles; i++ {
			dur := perCycle
			if i == cycles {
				dur += rem
			}
			splits = append(splits, models.WorkoutSplit{
				SplitIndex:  i,
				Label:       "چرخه " + ToPersianDigits(strconv.Itoa(i)),
				DurationSec: dur,
				AvgHR:       clampInt(avgHR-4+i*4, 80, 205),
			})
		}
		return splits
	}

	phases := []struct {
		label string
		share float64
		hrAdj int
	}{
		{label: "گرم‌کردن", share: 0.20, hrAdj: -15},
		{label: "بدنه اصلی تمرین", share: 0.45, hrAdj: 5},
		{label: "اوج تمرکز و فشار", share: 0.20, hrAdj: 12},
		{label: "سردکردن و کشش", share: 0.15, hrAdj: -18},
	}
	splits := make([]models.WorkoutSplit, 0, len(phases))
	used := 0
	for i, ph := range phases {
		dur := int(math.Round(float64(durationSec) * ph.share))
		if i == len(phases)-1 {
			dur = maxInt(1, durationSec-used)
		} else {
			used += dur
		}
		splits = append(splits, models.WorkoutSplit{
			SplitIndex:  i + 1,
			Label:       ph.label,
			DurationSec: dur,
			AvgHR:       clampInt(avgHR+ph.hrAdj, 70, 200),
		})
	}
	return splits
}

// ComputeTabataTotalSec computes total duration of a Tabata protocol in seconds.
func ComputeTabataTotalSec(prepareSec, workSec, restSec, rounds, cycles, cycleRestSec int) int {
	if rounds <= 0 || cycles <= 0 {
		return 0
	}
	oneCycle := rounds*workSec + maxInt(0, rounds-1)*restSec
	total := prepareSec + cycles*oneCycle + maxInt(0, cycles-1)*cycleRestSec
	return maxInt(0, total)
}

func (r *Repository) ensureStarterPerformanceData(ctx context.Context, userID int64) error {
	var profileExists int
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM user_health_profiles WHERE user_id = ?`, userID).Scan(&profileExists); err != nil {
		return fmt.Errorf("check user health profile: %w", err)
	}
	if profileExists == 0 {
		if _, err := r.db.ExecContext(ctx, `
			INSERT INTO user_health_profiles (
				user_id, age, gender, height_cm, weight_kg, target_weight_kg,
				resting_hr, max_hr, vo2max_est, injuries_json,
				weekly_distance_goal_km, weekly_active_minutes_goal, daily_steps_goal, daily_water_goal_ml
			) VALUES (?, 28, 'مرد', 178, 74.5, 72.0, 62, 188, 46.5, '[]', 25.0, 240, 10000, 2500)
			ON CONFLICT(user_id) DO NOTHING`, userID); err != nil {
			return fmt.Errorf("seed starter health profile: %w", err)
		}
	}

	var dailyCount int
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM daily_health_logs WHERE user_id = ?`, userID).Scan(&dailyCount); err != nil {
		return fmt.Errorf("check daily health logs: %w", err)
	}
	if dailyCount == 0 {
		if err := r.seedStarterDailyLogs(ctx, userID); err != nil {
			return err
		}
	}

	var workoutCount int
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM workout_logs WHERE user_id = ?`, userID).Scan(&workoutCount); err != nil {
		return fmt.Errorf("check workout logs: %w", err)
	}
	if workoutCount == 0 {
		if err := r.seedStarterWorkouts(ctx, userID); err != nil {
			return err
		}
	}

	var presetCount int
	if err := r.db.QueryRowContext(ctx, `SELECT COUNT(*) FROM tabata_presets WHERE user_id IS NULL`).Scan(&presetCount); err != nil {
		return fmt.Errorf("check system tabata presets: %w", err)
	}
	if presetCount == 0 {
		if err := r.seedSystemTabataPresets(ctx); err != nil {
			return err
		}
	}

	return nil
}

func (r *Repository) seedStarterDailyLogs(ctx context.Context, userID int64) error {
	type daySpec struct {
		offsetDays   int
		weight       float64
		sleepHours   float64
		sleepQuality int
		waterML      int
		steps        int
		mood         int
		soreness     int
		stress       int
		restingHR    int
		notes        string
	}
	specs := []daySpec{
		{-13, 75.2, 6.8, 3, 2100, 7400, 3, 3, 3, 64, "شروع هفته تمرینی با ریکاوری سبک"},
		{-12, 75.1, 7.4, 4, 2400, 9600, 4, 2, 2, 63, "خواب منظم و آب‌رسانی مناسب"},
		{-11, 75.0, 7.8, 4, 2600, 11200, 4, 2, 2, 62, "انرژی خوب برای تمرین هوازی"},
		{-10, 74.9, 7.0, 3, 2200, 8100, 4, 3, 3, 63, "کمی خستگی بعد از صعود کوهستانی"},
		{-9, 74.9, 8.1, 5, 2700, 10400, 5, 1, 2, 61, "خواب عمیق و آمادگی کامل"},
		{-8, 74.8, 7.6, 4, 2500, 9900, 4, 2, 2, 62, "تمرین پدل و کشش عصرگاهی"},
		{-7, 74.8, 7.2, 4, 2300, 8800, 4, 2, 2, 62, "روز متعادل و تمرکز کاری"},
		{-6, 74.7, 7.9, 4, 2650, 12100, 5, 2, 1, 61, "دویدن صبحگاهی در پارک ملت"},
		{-5, 74.7, 7.5, 4, 2500, 10800, 4, 2, 2, 62, "رکاب‌زنی دور دریاچه چیتگر"},
		{-4, 74.6, 8.2, 5, 2800, 9200, 5, 1, 1, 60, "جلسه یوگا و موبیلیتی عالی"},
		{-3, 74.6, 7.1, 3, 2400, 13400, 4, 3, 2, 63, "کوهپیمایی ولنجک تا توچال"},
		{-2, 74.6, 7.7, 4, 2550, 9800, 4, 2, 2, 61, "تمرین انفجاری تاباتا در استودیو"},
		{-1, 74.5, 8.0, 5, 2700, 11600, 5, 2, 1, 61, "تمپو پارک ملت و ریکاوری سریع"},
		{0, 74.5, 7.8, 4, 2500, 10200, 4, 2, 2, 61, "آماده برای تمرین هدفمند امروز"},
	}

	now := time.Now().UTC()
	for _, s := range specs {
		dt := now.AddDate(0, 0, s.offsetDays)
		logDate := dt.Format("2006-01-02")
		dateLabel := JalaliDateLabel(dt)
		score, _, _ := ComputeReadiness(s.sleepHours, s.sleepQuality, s.soreness, s.stress, s.mood, s.waterML, s.steps, 2500, 10000)

		if _, err := r.db.ExecContext(ctx, `
			INSERT INTO daily_health_logs (
				user_id, log_date, date_label, weight_kg, sleep_hours, sleep_quality,
				water_ml, steps_count, mood_level, soreness_level, stress_level,
				resting_hr, readiness_score, notes
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
			ON CONFLICT(user_id, log_date) DO NOTHING`,
			userID, logDate, dateLabel, s.weight, s.sleepHours, s.sleepQuality,
			s.waterML, s.steps, s.mood, s.soreness, s.stress,
			s.restingHR, score, s.notes,
		); err != nil {
			return fmt.Errorf("seed daily health log %s: %w", logDate, err)
		}
	}
	return nil
}

func (r *Repository) seedStarterWorkouts(ctx context.Context, userID int64) error {
	now := time.Now().UTC()
	workouts := buildStarterWorkouts(now)

	for _, w := range workouts {
		tabataJSON := "{}"
		if w.TabataConfig != nil {
			b, err := json.Marshal(w.TabataConfig)
			if err != nil {
				return fmt.Errorf("marshal starter tabata config: %w", err)
			}
			tabataJSON = string(b)
		}
		zonesJSON, err := json.Marshal(w.HRZones)
		if err != nil {
			return fmt.Errorf("marshal starter hr zones: %w", err)
		}
		splitsJSON, err := json.Marshal(w.Splits)
		if err != nil {
			return fmt.Errorf("marshal starter splits: %w", err)
		}
		routeJSON, err := json.Marshal(w.RoutePoints)
		if err != nil {
			return fmt.Errorf("marshal starter route points: %w", err)
		}

		if _, err := r.db.ExecContext(ctx, `
			INSERT INTO workout_logs (
				user_id, workout_type, title, sport, date_label, recorded_at,
				duration_sec, distance_km, elevation_gain_m, calories_kcal,
				avg_pace_sec_per_km, avg_hr, max_hr, cadence, rpe,
				feeling_label, gear_name, segment_name,
				tabata_config_json, hr_zones_json, splits_json, route_points_json,
				kudos_count, kudos_given, notes
			) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, ?)`,
			userID, w.WorkoutType, w.Title, w.Sport, w.DateLabel, w.RecordedAt,
			w.DurationSec, w.DistanceKM, w.ElevationGainM, w.CaloriesKCAL,
			w.AvgPaceSecPerKM, w.AvgHR, w.MaxHR, w.Cadence, w.RPE,
			w.FeelingLabel, w.GearName, w.SegmentName,
			tabataJSON, string(zonesJSON), string(splitsJSON), string(routeJSON),
			w.KudosCount, w.Notes,
		); err != nil {
			return fmt.Errorf("seed starter workout %q: %w", w.Title, err)
		}
	}
	return nil
}

func (r *Repository) seedSystemTabataPresets(ctx context.Context) error {
	presets := []models.TabataPreset{
		{
			Title:         "تاباتای کلاسیک چربی‌سوزی",
			Subtitle:      "پروتکل استاندارد ۲۰/۱۰ برای افزایش توان متابولیک",
			SportFocus:    "HIIT",
			PrepareSec:    10,
			WorkSec:       20,
			RestSec:       10,
			Rounds:        8,
			Cycles:        3,
			CycleRestSec:  60,
			Exercises:     []string{"برپی انفجاری", "اسکات پرشی", "کوهنوردی سریع", "زانوبلند درجا"},
			EstimatedKCAL: 210,
		},
		{
			Title:         "چابکی و انفجار پدل",
			Subtitle:      "تقویت واکنش جانبی، اسپلیت‌استپ و شتاب‌گیری در زمین پدل",
			SportFocus:    "پدل",
			PrepareSec:    10,
			WorkSec:       25,
			RestSec:       15,
			Rounds:        6,
			Cycles:        3,
			CycleRestSec:  45,
			Exercises:     []string{"شفل جانبی سریع", "لانج جهشی", "اسکیت پرشی", "پله چابکی"},
			EstimatedKCAL: 225,
		},
		{
			Title:         "استقامت هوازی دویدن",
			Subtitle:      "تکرارهای سرعتی برای بهبود VO2Max و کادنس دویدن",
			SportFocus:    "دویدن",
			PrepareSec:    15,
			WorkSec:       30,
			RestSec:       15,
			Rounds:        8,
			Cycles:        2,
			CycleRestSec:  60,
			Exercises:     []string{"اسپرینت تپه", "گام بلند پرشی", "زانوبلند سرعتی", "پرش دوتایی"},
			EstimatedKCAL: 250,
		},
		{
			Title:         "ریست هسته بدن و موبیلیتی",
			Subtitle:      "پایداری میان‌تنه و ریکاوری فعال بدون فشار مفصلی",
			SportFocus:    "تندرستی و ریکاوری",
			PrepareSec:    10,
			WorkSec:       30,
			RestSec:       15,
			Rounds:        6,
			Cycles:        2,
			CycleRestSec:  40,
			Exercises:     []string{"پلانک چرخشی", "باگ مرده کنترل‌شده", "پل باسن تک‌لا", "بازشدن قفسه سینه"},
			EstimatedKCAL: 120,
		},
	}

	for _, p := range presets {
		exBytes, err := json.Marshal(p.Exercises)
		if err != nil {
			return fmt.Errorf("marshal tabata preset exercises: %w", err)
		}
		if _, err := r.db.ExecContext(ctx, `
			INSERT INTO tabata_presets (
				user_id, title, subtitle, sport_focus,
				prepare_sec, work_sec, rest_sec, rounds, cycles, cycle_rest_sec,
				exercises_json, estimated_kcal
			) VALUES (NULL, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
			p.Title, p.Subtitle, p.SportFocus,
			p.PrepareSec, p.WorkSec, p.RestSec, p.Rounds, p.Cycles, p.CycleRestSec,
			string(exBytes), p.EstimatedKCAL,
		); err != nil {
			return fmt.Errorf("seed system tabata preset %q: %w", p.Title, err)
		}
	}
	return nil
}

func buildStarterWorkouts(now time.Time) []models.WorkoutLog {
	mellatRoute := generateLoopRoute(
		30,
		35.7770, 35.7865,
		51.4085, 51.4138,
		1382, 1428,
		6.4,
		154, 285,
	)
	velenjakRoute := generateClimbRoute(
		30,
		35.8042, 35.8188,
		51.3965, 51.4038,
		1740, 1965,
		4.8,
		158, 560,
	)
	chitgarRoute := generateLoopRoute(
		32,
		35.7385, 35.7515,
		51.2065, 51.2235,
		1265, 1292,
		16.2,
		142, 145,
	)
	saadatAbadRoute := generateLoopRoute(
		26,
		35.7815, 35.7842,
		51.3740, 51.3775,
		1455, 1466,
		2.6,
		146, 360,
	)

	d1 := now.AddDate(0, 0, -1)
	d2 := now.AddDate(0, 0, -2)
	d3 := now.AddDate(0, 0, -3)
	d4 := now.AddDate(0, 0, -4)
	d5 := now.AddDate(0, 0, -5)
	d7 := now.AddDate(0, 0, -7)

	tabataCfg := &models.TabataConfig{
		PrepareSec:   10,
		WorkSec:      20,
		RestSec:      10,
		Rounds:       8,
		Cycles:       3,
		CycleRestSec: 60,
		Exercises:    []string{"برپی انفجاری", "اسکات پرشی", "کوهنوردی سریع", "شفل جانبی"},
	}

	return []models.WorkoutLog{
		{
			WorkoutType:     "gps_endurance",
			Title:           "تمپو صبحگاهی پارک ملت و بلوار ولیعصر",
			Sport:           "دویدن",
			DateLabel:       JalaliDateLabel(d1),
			RecordedAt:      d1.Format("2006-01-02 07:15:00"),
			DurationSec:     1860,
			DistanceKM:      6.4,
			ElevationGainM:  68,
			CaloriesKCAL:    495,
			AvgPaceSecPerKM: 290,
			AvgHR:           156,
			MaxHR:           175,
			Cadence:         174,
			RPE:             7,
			FeelingLabel:    "پرقدرت",
			GearName:        "نایکی پگاسوس ۴۱",
			SegmentName:     "مسیر چنارهای پارک ملت تا جام‌جم",
			HRZones:         SynthesizeHRZones(62, 188, 1860, 7, "gps_endurance"),
			Splits:          SynthesizeSplits(1860, 6.4, 68, 290, 156, nil),
			RoutePoints:     mellatRoute,
			KudosCount:      14,
			Notes:           "هوای خنک صبحگاهی و حفظ کادنس ثابت در شیب ملایم ولیعصر.",
		},
		{
			WorkoutType:    "tabata_hiit",
			Title:          "تمرین تاباتا چربی‌سوزی و توان انفجاری",
			Sport:          "HIIT و تاباتا",
			DateLabel:      JalaliDateLabel(d2),
			RecordedAt:     d2.Format("2006-01-02 18:30:00"),
			DurationSec:    1080,
			DistanceKM:     0,
			ElevationGainM: 0,
			CaloriesKCAL:   235,
			AvgHR:          162,
			MaxHR:          182,
			Cadence:        0,
			RPE:            8,
			FeelingLabel:   "انفجاری",
			GearName:       "مت تمرینی هیلمو",
			SegmentName:    "استودیو تاباتای هیلمو",
			TabataConfig:   tabataCfg,
			HRZones:        SynthesizeHRZones(62, 188, 1080, 8, "tabata_hiit"),
			Splits:         SynthesizeSplits(1080, 0, 0, 0, 162, tabataCfg),
			RoutePoints:    []models.RoutePoint{},
			KudosCount:     9,
			Notes:          "۳ چرخه کامل ۲۰ ثانیه فشار حداکثری و ۱۰ ثانیه استراحت با ضربان بالا.",
		},
		{
			WorkoutType:     "gps_endurance",
			Title:           "صعود کوهستانی ولنجک تا ایستگاه توچال",
			Sport:           "کوهنوردی و تریل",
			DateLabel:       JalaliDateLabel(d3),
			RecordedAt:      d3.Format("2006-01-02 06:30:00"),
			DurationSec:     2940,
			DistanceKM:      4.8,
			ElevationGainM:  225,
			CaloriesKCAL:    580,
			AvgPaceSecPerKM: 612,
			AvgHR:           158,
			MaxHR:           179,
			Cadence:         148,
			RPE:             8,
			FeelingLabel:    "چالشی",
			GearName:        "سالومون اسپیدکراس ۶",
			SegmentName:     "مسیر بام تهران به ایستگاه یک توچال",
			HRZones:         SynthesizeHRZones(62, 188, 2940, 8, "gps_endurance"),
			Splits:          SynthesizeSplits(2940, 4.8, 225, 612, 158, nil),
			RoutePoints:     velenjakRoute,
			KudosCount:      21,
			Notes:           "شیب پیوسته از ارتفاع ۱۷۴۰ به ۱۹۶۵ متر با تمرکز روی تنفس ریتمیک.",
		},
		{
			WorkoutType:    "recovery",
			Title:          "جلسه ریکاوری، موبیلیتی و یوگا",
			Sport:          "یوگا و تندرستی",
			DateLabel:      JalaliDateLabel(d4),
			RecordedAt:     d4.Format("2006-01-02 08:00:00"),
			DurationSec:    2400,
			DistanceKM:     0,
			ElevationGainM: 0,
			CaloriesKCAL:   165,
			AvgHR:          102,
			MaxHR:          122,
			Cadence:        0,
			RPE:            3,
			FeelingLabel:   "آرام و سبک",
			GearName:       "مت چوب‌پنبه ۴ میلی‌متری",
			SegmentName:    "استودیو آرامش الهیه",
			HRZones:        SynthesizeHRZones(62, 188, 2400, 3, "recovery"),
			Splits:         SynthesizeSplits(2400, 0, 0, 0, 102, nil),
			RoutePoints:    []models.RoutePoint{},
			KudosCount:     7,
			Notes:          "کشش همسترینگ، بازکردن لگن و تنفس جعبه‌ای برای بازسازی عضلانی.",
		},
		{
			WorkoutType:     "gps_endurance",
			Title:           "رکاب‌زنی استقامتی دور دریاچه چیتگر",
			Sport:           "دوچرخه‌سواری",
			DateLabel:       JalaliDateLabel(d5),
			RecordedAt:      d5.Format("2006-01-02 16:45:00"),
			DurationSec:     2460,
			DistanceKM:      16.2,
			ElevationGainM:  52,
			CaloriesKCAL:    520,
			AvgPaceSecPerKM: 152,
			AvgHR:           142,
			MaxHR:           166,
			Cadence:         86,
			RPE:             6,
			FeelingLabel:    "روان",
			GearName:        "جاینت اسکپ دیسک",
			SegmentName:     "پیست ساحلی دریاچه شهدای خلیج فارس",
			HRZones:         SynthesizeHRZones(62, 188, 2460, 6, "gps_endurance"),
			Splits:          SynthesizeSplits(2460, 16.2, 52, 152, 142, nil),
			RoutePoints:     chitgarRoute,
			KudosCount:      18,
			Notes:           "دو دور کامل پیست دوچرخه کنار دریاچه با باد ملایم غربی.",
		},
		{
			WorkoutType:     "gps_endurance",
			Title:           "پدل و چابکی زمین سعادت‌آباد",
			Sport:           "پدل",
			DateLabel:       JalaliDateLabel(d7),
			RecordedAt:      d7.Format("2006-01-02 19:00:00"),
			DurationSec:     3600,
			DistanceKM:      2.6,
			ElevationGainM:  12,
			CaloriesKCAL:    540,
			AvgPaceSecPerKM: 360,
			AvgHR:           146,
			MaxHR:           172,
			Cadence:         132,
			RPE:             7,
			FeelingLabel:    "رقابتی",
			GearName:        "راکت بابولات وایپر",
			SegmentName:     "مجموعه پدل و تنیس سعادت‌آباد",
			HRZones:         SynthesizeHRZones(62, 188, 3600, 7, "gps_endurance"),
			Splits:          SynthesizeSplits(3600, 2.6, 12, 360, 146, nil),
			RoutePoints:     saadatAbadRoute,
			KudosCount:      12,
			Notes:           "مسابقه دونفره سه ست همراه با تمرین واکنش سریع روی تور.",
		},
	}
}

func generateLoopRoute(
	points int,
	minLat, maxLat, minLng, maxLng, minElev, maxElev, totalDistKM float64,
	baseHR, basePaceSec int,
) []models.RoutePoint {
	centerLat := (minLat + maxLat) / 2.0
	centerLng := (minLng + maxLng) / 2.0
	radLat := (maxLat - minLat) / 2.0
	radLng := (maxLng - minLng) / 2.0
	midElev := (minElev + maxElev) / 2.0
	ampElev := (maxElev - minElev) / 2.0

	out := make([]models.RoutePoint, 0, points)
	for i := 0; i < points; i++ {
		t := float64(i) / float64(points-1)
		angle := t * 2.0 * math.Pi
		lat := centerLat + radLat*0.92*math.Sin(angle)
		lng := centerLng + radLng*0.92*math.Cos(angle)
		elev := midElev + ampElev*math.Sin(angle+0.4)
		hr := baseHR + int(math.Round(12.0*math.Sin(t*math.Pi)+4.0*math.Cos(angle*2.0)))
		pace := basePaceSec + int(math.Round(10.0*math.Sin(angle+0.8)))
		dist := math.Round((totalDistKM*t)*100) / 100

		out = append(out, models.RoutePoint{
			Lat:     math.Round(lat*1000000) / 1000000,
			Lng:     math.Round(lng*1000000) / 1000000,
			Elev:    math.Round(elev*10) / 10,
			HR:      clampInt(hr, 90, 195),
			PaceSec: maxInt(90, pace),
			DistKM:  dist,
		})
	}
	return out
}

func generateClimbRoute(
	points int,
	minLat, maxLat, minLng, maxLng, minElev, maxElev, totalDistKM float64,
	baseHR, basePaceSec int,
) []models.RoutePoint {
	out := make([]models.RoutePoint, 0, points)
	for i := 0; i < points; i++ {
		t := float64(i) / float64(points-1)
		wiggle := 0.12 * math.Sin(t*4.0*math.Pi)
		lat := minLat + (maxLat-minLat)*t
		lngFrac := math.Min(1.0, math.Max(0.0, 0.25+0.55*t+wiggle))
		lng := minLng + (maxLng-minLng)*lngFrac
		elev := minElev + (maxElev-minElev)*t
		hr := baseHR + int(math.Round(16.0*t+3.0*math.Sin(t*6.0)))
		pace := basePaceSec + int(math.Round(35.0*t-12.0*math.Cos(t*5.0)))
		dist := math.Round((totalDistKM*t)*100) / 100

		out = append(out, models.RoutePoint{
			Lat:     math.Round(lat*1000000) / 1000000,
			Lng:     math.Round(lng*1000000) / 1000000,
			Elev:    math.Round(elev*10) / 10,
			HR:      clampInt(hr, 95, 195),
			PaceSec: maxInt(120, pace),
			DistKM:  dist,
		})
	}
	return out
}

func (r *Repository) GetHealthProfile(ctx context.Context, userID int64) (models.HealthProfile, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.HealthProfile{}, err
	}
	return r.loadHealthProfile(ctx, userID)
}

func (r *Repository) loadHealthProfile(ctx context.Context, userID int64) (models.HealthProfile, error) {
	var hp models.HealthProfile
	var injuriesJSON string
	err := r.db.QueryRowContext(ctx, `
		SELECT user_id, age, gender, height_cm, weight_kg, target_weight_kg,
		       resting_hr, max_hr, vo2max_est, injuries_json,
		       weekly_distance_goal_km, weekly_active_minutes_goal,
		       daily_steps_goal, daily_water_goal_ml, updated_at
		FROM user_health_profiles
		WHERE user_id = ?`, userID,
	).Scan(
		&hp.UserID, &hp.Age, &hp.Gender, &hp.HeightCM, &hp.WeightKG, &hp.TargetWeightKG,
		&hp.RestingHR, &hp.MaxHR, &hp.VO2MaxEst, &injuriesJSON,
		&hp.WeeklyDistanceGoalKM, &hp.WeeklyActiveMinutesGoal,
		&hp.DailyStepsGoal, &hp.DailyWaterGoalML, &hp.UpdatedAt,
	)
	if errors.Is(err, sql.ErrNoRows) {
		return models.HealthProfile{}, ErrNotFound
	}
	if err != nil {
		return models.HealthProfile{}, fmt.Errorf("load health profile: %w", err)
	}

	hp.Injuries = decodeStringSlice(injuriesJSON)
	enrichHealthProfile(&hp)
	return hp, nil
}

func buildSurveyHealthProfileUpdate(req models.SubmitSurveyRequest) (models.UpdateHealthProfileRequest, bool, error) {
	var hpReq models.UpdateHealthProfileRequest
	hasAny := false

	if req.Age != nil {
		if *req.Age < 10 || *req.Age > 100 {
			return hpReq, false, fmt.Errorf("%w: سن باید بین ۱۰ تا ۱۰۰ سال باشد", ErrValidation)
		}
		hpReq.Age = req.Age
		hasAny = true
	}
	if g := NormalizePersian(req.Gender); g != "" {
		hpReq.Gender = &g
		hasAny = true
	}
	if req.HeightCM != nil {
		if *req.HeightCM < 100 || *req.HeightCM > 250 {
			return hpReq, false, fmt.Errorf("%w: قد باید بین ۱۰۰ تا ۲۵۰ سانتی‌متر باشد", ErrValidation)
		}
		hpReq.HeightCM = req.HeightCM
		hasAny = true
	}
	if req.WeightKG != nil {
		if *req.WeightKG < 30 || *req.WeightKG > 250 {
			return hpReq, false, fmt.Errorf("%w: وزن باید بین ۳۰ تا ۲۵۰ کیلوگرم باشد", ErrValidation)
		}
		hpReq.WeightKG = req.WeightKG
		hasAny = true
	}
	if req.RestingHR != nil {
		if *req.RestingHR < 35 || *req.RestingHR > 130 {
			return hpReq, false, fmt.Errorf("%w: ضربان قلب استراحت باید بین ۳۵ تا ۱۳۰ باشد", ErrValidation)
		}
		hpReq.RestingHR = req.RestingHR
		hasAny = true
	}
	if req.Injuries != nil {
		inj := append([]string(nil), req.Injuries...)
		hpReq.Injuries = &inj
		hasAny = true
	}
	if req.DailyStepsGoal != nil {
		if *req.DailyStepsGoal < 1000 || *req.DailyStepsGoal > 50000 {
			return hpReq, false, fmt.Errorf("%w: هدف گام روزانه باید بین ۱۰۰۰ تا ۵۰۰۰۰ باشد", ErrValidation)
		}
		hpReq.DailyStepsGoal = req.DailyStepsGoal
		hasAny = true
	}
	if req.DailyWaterGoalML != nil {
		if *req.DailyWaterGoalML < 500 || *req.DailyWaterGoalML > 8000 {
			return hpReq, false, fmt.Errorf("%w: هدف مصرف آب روزانه باید بین ۵۰۰ تا ۸۰۰۰ میلی‌لیتر باشد", ErrValidation)
		}
		hpReq.DailyWaterGoalML = req.DailyWaterGoalML
		hasAny = true
	}
	return hpReq, hasAny, nil
}

func enrichHealthProfile(hp *models.HealthProfile) {
	hp.MaxHR = ComputeMaxHR(hp.Age, hp.MaxHR)
	hp.BMI, hp.BMICategory = ComputeBMI(hp.WeightKG, hp.HeightCM)
	hp.BMR = ComputeBMR(hp.WeightKG, hp.HeightCM, hp.Age, hp.Gender)
	hp.HRZones = ComputeKarvonenZones(hp.RestingHR, hp.MaxHR)
}

func (r *Repository) UpdateHealthProfile(ctx context.Context, userID int64, req models.UpdateHealthProfileRequest) (models.HealthProfile, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.HealthProfile{}, err
	}
	hp, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.HealthProfile{}, err
	}

	ageChanged := false
	if req.Age != nil {
		if *req.Age < 10 || *req.Age > 100 {
			return models.HealthProfile{}, fmt.Errorf("%w: سن باید بین ۱۰ تا ۱۰۰ سال باشد", ErrValidation)
		}
		ageChanged = *req.Age != hp.Age
		hp.Age = *req.Age
	}
	if req.Gender != nil {
		g := NormalizePersian(*req.Gender)
		if g == "" {
			return models.HealthProfile{}, fmt.Errorf("%w: جنسیت نمی‌تواند خالی باشد", ErrValidation)
		}
		hp.Gender = g
	}
	if req.HeightCM != nil {
		if *req.HeightCM < 100 || *req.HeightCM > 250 {
			return models.HealthProfile{}, fmt.Errorf("%w: قد باید بین ۱۰۰ تا ۲۵۰ سانتی‌متر باشد", ErrValidation)
		}
		hp.HeightCM = *req.HeightCM
	}
	if req.WeightKG != nil {
		if *req.WeightKG < 30 || *req.WeightKG > 250 {
			return models.HealthProfile{}, fmt.Errorf("%w: وزن باید بین ۳۰ تا ۲۵۰ کیلوگرم باشد", ErrValidation)
		}
		hp.WeightKG = *req.WeightKG
	}
	if req.TargetWeightKG != nil {
		if *req.TargetWeightKG < 30 || *req.TargetWeightKG > 250 {
			return models.HealthProfile{}, fmt.Errorf("%w: وزن هدف باید بین ۳۰ تا ۲۵۰ کیلوگرم باشد", ErrValidation)
		}
		hp.TargetWeightKG = *req.TargetWeightKG
	}
	if req.RestingHR != nil {
		if *req.RestingHR < 35 || *req.RestingHR > 130 {
			return models.HealthProfile{}, fmt.Errorf("%w: ضربان قلب استراحت باید بین ۳۵ تا ۱۳۰ باشد", ErrValidation)
		}
		hp.RestingHR = *req.RestingHR
	}
	if req.MaxHR != nil {
		if *req.MaxHR == 0 {
			hp.MaxHR = ComputeMaxHR(hp.Age, 0)
		} else if *req.MaxHR < 100 || *req.MaxHR > 230 {
			return models.HealthProfile{}, fmt.Errorf("%w: حداکثر ضربان قلب باید بین ۱۰۰ تا ۲۳۰ باشد", ErrValidation)
		} else {
			hp.MaxHR = *req.MaxHR
		}
	} else if ageChanged {
		hp.MaxHR = ComputeMaxHR(hp.Age, 0)
	}
	if req.VO2MaxEst != nil {
		if *req.VO2MaxEst < 15 || *req.VO2MaxEst > 90 {
			return models.HealthProfile{}, fmt.Errorf("%w: مقدار VO2Max باید بین ۱۵ تا ۹۰ باشد", ErrValidation)
		}
		hp.VO2MaxEst = *req.VO2MaxEst
	}
	if req.Injuries != nil {
		hp.Injuries = normalizeUniqueStrings(*req.Injuries)
	}
	if req.WeeklyDistanceGoalKM != nil {
		if *req.WeeklyDistanceGoalKM < 1 || *req.WeeklyDistanceGoalKM > 500 {
			return models.HealthProfile{}, fmt.Errorf("%w: هدف مسافت هفتگی باید بین ۱ تا ۵۰۰ کیلومتر باشد", ErrValidation)
		}
		hp.WeeklyDistanceGoalKM = *req.WeeklyDistanceGoalKM
	}
	if req.WeeklyActiveMinutesGoal != nil {
		if *req.WeeklyActiveMinutesGoal < 15 || *req.WeeklyActiveMinutesGoal > 2000 {
			return models.HealthProfile{}, fmt.Errorf("%w: هدف دقایق فعال هفتگی باید بین ۱۵ تا ۲۰۰۰ دقیقه باشد", ErrValidation)
		}
		hp.WeeklyActiveMinutesGoal = *req.WeeklyActiveMinutesGoal
	}
	if req.DailyStepsGoal != nil {
		if *req.DailyStepsGoal < 1000 || *req.DailyStepsGoal > 50000 {
			return models.HealthProfile{}, fmt.Errorf("%w: هدف گام روزانه باید بین ۱۰۰۰ تا ۵۰۰۰۰ باشد", ErrValidation)
		}
		hp.DailyStepsGoal = *req.DailyStepsGoal
	}
	if req.DailyWaterGoalML != nil {
		if *req.DailyWaterGoalML < 500 || *req.DailyWaterGoalML > 8000 {
			return models.HealthProfile{}, fmt.Errorf("%w: هدف مصرف آب روزانه باید بین ۵۰۰ تا ۸۰۰۰ میلی‌لیتر باشد", ErrValidation)
		}
		hp.DailyWaterGoalML = *req.DailyWaterGoalML
	}

	injBytes, err := json.Marshal(hp.Injuries)
	if err != nil {
		return models.HealthProfile{}, fmt.Errorf("encode injuries: %w", err)
	}

	if _, err := r.db.ExecContext(ctx, `
		UPDATE user_health_profiles
		SET age = ?, gender = ?, height_cm = ?, weight_kg = ?, target_weight_kg = ?,
		    resting_hr = ?, max_hr = ?, vo2max_est = ?, injuries_json = ?,
		    weekly_distance_goal_km = ?, weekly_active_minutes_goal = ?,
		    daily_steps_goal = ?, daily_water_goal_ml = ?, updated_at = datetime('now')
		WHERE user_id = ?`,
		hp.Age, hp.Gender, hp.HeightCM, hp.WeightKG, hp.TargetWeightKG,
		hp.RestingHR, hp.MaxHR, hp.VO2MaxEst, string(injBytes),
		hp.WeeklyDistanceGoalKM, hp.WeeklyActiveMinutesGoal,
		hp.DailyStepsGoal, hp.DailyWaterGoalML, userID,
	); err != nil {
		return models.HealthProfile{}, fmt.Errorf("update health profile: %w", err)
	}

	return r.loadHealthProfile(ctx, userID)
}

func (r *Repository) LogDailyHealth(ctx context.Context, userID int64, req models.LogDailyHealthRequest) (models.LogDailyHealthResponse, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.LogDailyHealthResponse{}, err
	}
	hp, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.LogDailyHealthResponse{}, err
	}

	logDate := strings.TrimSpace(NormalizeDigits(req.LogDate))
	var parsedTime time.Time
	if logDate == "" {
		parsedTime = time.Now().UTC()
		logDate = parsedTime.Format("2006-01-02")
	} else {
		parsedTime, err = time.Parse("2006-01-02", logDate)
		if err != nil {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: فرمت تاریخ باید YYYY-MM-DD باشد", ErrValidation)
		}
	}

	dateLabel := NormalizePersian(req.DateLabel)
	if dateLabel == "" {
		dateLabel = JalaliDateLabel(parsedTime)
	}

	// Load existing log for logDate if present so partial check-ins preserve unsubmitted fields.
	current := models.DailyHealthLog{
		UserID:        userID,
		LogDate:       logDate,
		DateLabel:     dateLabel,
		WeightKG:      hp.WeightKG,
		SleepHours:    7.5,
		SleepQuality:  4,
		WaterML:       2000,
		StepsCount:    8000,
		MoodLevel:     4,
		SorenessLevel: 2,
		StressLevel:   2,
		RestingHR:     hp.RestingHR,
	}
	var existing models.DailyHealthLog
	err = r.db.QueryRowContext(ctx, `
		SELECT id, weight_kg, sleep_hours, sleep_quality, water_ml, steps_count,
		       mood_level, soreness_level, stress_level, resting_hr, notes
		FROM daily_health_logs
		WHERE user_id = ? AND log_date = ?`, userID, logDate,
	).Scan(
		&existing.ID, &existing.WeightKG, &existing.SleepHours, &existing.SleepQuality,
		&existing.WaterML, &existing.StepsCount, &existing.MoodLevel, &existing.SorenessLevel,
		&existing.StressLevel, &existing.RestingHR, &existing.Notes,
	)
	if err == nil {
		current.WeightKG = existing.WeightKG
		current.SleepHours = existing.SleepHours
		current.SleepQuality = existing.SleepQuality
		current.WaterML = existing.WaterML
		current.StepsCount = existing.StepsCount
		current.MoodLevel = existing.MoodLevel
		current.SorenessLevel = existing.SorenessLevel
		current.StressLevel = existing.StressLevel
		current.RestingHR = existing.RestingHR
		current.Notes = existing.Notes
	} else if !errors.Is(err, sql.ErrNoRows) {
		return models.LogDailyHealthResponse{}, fmt.Errorf("lookup existing daily log: %w", err)
	}

	if req.WeightKG != nil {
		if *req.WeightKG < 30 || *req.WeightKG > 250 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: وزن باید بین ۳۰ تا ۲۵۰ کیلوگرم باشد", ErrValidation)
		}
		current.WeightKG = *req.WeightKG
	}
	if req.SleepHours != nil {
		if *req.SleepHours < 0 || *req.SleepHours > 24 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: ساعات خواب باید بین ۰ تا ۲۴ باشد", ErrValidation)
		}
		current.SleepHours = *req.SleepHours
	}
	if req.SleepQuality != nil {
		if *req.SleepQuality < 1 || *req.SleepQuality > 5 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: کیفیت خواب باید بین ۱ تا ۵ باشد", ErrValidation)
		}
		current.SleepQuality = *req.SleepQuality
	}
	if req.WaterML != nil {
		if *req.WaterML < 0 || *req.WaterML > 15000 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: میزان آب مصرفی معتبر نیست", ErrValidation)
		}
		current.WaterML = *req.WaterML
	}
	if req.StepsCount != nil {
		if *req.StepsCount < 0 || *req.StepsCount > 100000 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: تعداد گام‌ها معتبر نیست", ErrValidation)
		}
		current.StepsCount = *req.StepsCount
	}
	if req.MoodLevel != nil {
		if *req.MoodLevel < 1 || *req.MoodLevel > 5 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: سطح حال روحی باید بین ۱ تا ۵ باشد", ErrValidation)
		}
		current.MoodLevel = *req.MoodLevel
	}
	if req.SorenessLevel != nil {
		if *req.SorenessLevel < 1 || *req.SorenessLevel > 5 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: سطح کوفتگی عضلانی باید بین ۱ تا ۵ باشد", ErrValidation)
		}
		current.SorenessLevel = *req.SorenessLevel
	}
	if req.StressLevel != nil {
		if *req.StressLevel < 1 || *req.StressLevel > 5 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: سطح استرس باید بین ۱ تا ۵ باشد", ErrValidation)
		}
		current.StressLevel = *req.StressLevel
	}
	if req.RestingHR != nil {
		if *req.RestingHR < 35 || *req.RestingHR > 140 {
			return models.LogDailyHealthResponse{}, fmt.Errorf("%w: ضربان قلب استراحت باید بین ۳۵ تا ۱۴۰ باشد", ErrValidation)
		}
		current.RestingHR = *req.RestingHR
	}
	if req.Notes != nil {
		current.Notes = NormalizePersian(*req.Notes)
	}

	score, label, advice := ComputeReadiness(
		current.SleepHours, current.SleepQuality, current.SorenessLevel,
		current.StressLevel, current.MoodLevel, current.WaterML, current.StepsCount,
		hp.DailyWaterGoalML, hp.DailyStepsGoal,
	)
	current.ReadinessScore = score
	current.ReadinessLabel = label
	current.ReadinessAdvice = advice

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.LogDailyHealthResponse{}, fmt.Errorf("begin daily health tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	if _, err := tx.ExecContext(ctx, `
		INSERT INTO daily_health_logs (
			user_id, log_date, date_label, weight_kg, sleep_hours, sleep_quality,
			water_ml, steps_count, mood_level, soreness_level, stress_level,
			resting_hr, readiness_score, notes
		) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
		ON CONFLICT(user_id, log_date) DO UPDATE SET
			date_label = excluded.date_label,
			weight_kg = excluded.weight_kg,
			sleep_hours = excluded.sleep_hours,
			sleep_quality = excluded.sleep_quality,
			water_ml = excluded.water_ml,
			steps_count = excluded.steps_count,
			mood_level = excluded.mood_level,
			soreness_level = excluded.soreness_level,
			stress_level = excluded.stress_level,
			resting_hr = excluded.resting_hr,
			readiness_score = excluded.readiness_score,
			notes = excluded.notes`,
		userID, current.LogDate, current.DateLabel, current.WeightKG, current.SleepHours, current.SleepQuality,
		current.WaterML, current.StepsCount, current.MoodLevel, current.SorenessLevel, current.StressLevel,
		current.RestingHR, current.ReadinessScore, current.Notes,
	); err != nil {
		return models.LogDailyHealthResponse{}, fmt.Errorf("upsert daily health log: %w", err)
	}

	if req.WeightKG != nil || req.RestingHR != nil {
		if _, err := tx.ExecContext(ctx, `
			UPDATE user_health_profiles
			SET weight_kg = ?, resting_hr = ?, updated_at = datetime('now')
			WHERE user_id = ?`,
			current.WeightKG, current.RestingHR, userID,
		); err != nil {
			return models.LogDailyHealthResponse{}, fmt.Errorf("sync daily metrics to health profile: %w", err)
		}
	}

	if err := tx.Commit(); err != nil {
		return models.LogDailyHealthResponse{}, fmt.Errorf("commit daily health tx: %w", err)
	}

	savedLog, err := r.getDailyLogByDate(ctx, userID, current.LogDate, hp.DailyWaterGoalML, hp.DailyStepsGoal)
	if err != nil {
		return models.LogDailyHealthResponse{}, err
	}
	updatedHP, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.LogDailyHealthResponse{}, err
	}

	return models.LogDailyHealthResponse{
		DailyLog:      savedLog,
		HealthProfile: updatedHP,
		Message:       "چک‌این روزانه سلامت ثبت شد و امتیاز آمادگی به‌روزرسانی گردید.",
	}, nil
}

func (r *Repository) getDailyLogByDate(ctx context.Context, userID int64, logDate string, waterGoalML, stepsGoal int) (models.DailyHealthLog, error) {
	var d models.DailyHealthLog
	err := r.db.QueryRowContext(ctx, `
		SELECT id, user_id, log_date, date_label, weight_kg, sleep_hours, sleep_quality,
		       water_ml, steps_count, mood_level, soreness_level, stress_level,
		       resting_hr, readiness_score, notes, created_at
		FROM daily_health_logs
		WHERE user_id = ? AND log_date = ?`, userID, logDate,
	).Scan(
		&d.ID, &d.UserID, &d.LogDate, &d.DateLabel, &d.WeightKG, &d.SleepHours, &d.SleepQuality,
		&d.WaterML, &d.StepsCount, &d.MoodLevel, &d.SorenessLevel, &d.StressLevel,
		&d.RestingHR, &d.ReadinessScore, &d.Notes, &d.CreatedAt,
	)
	if err != nil {
		return models.DailyHealthLog{}, fmt.Errorf("load daily log %s: %w", logDate, err)
	}
	enrichDailyLog(&d, waterGoalML, stepsGoal)
	return d, nil
}

func enrichDailyLog(d *models.DailyHealthLog, waterGoalML, stepsGoal int) {
	score, label, advice := ComputeReadiness(
		d.SleepHours, d.SleepQuality, d.SorenessLevel, d.StressLevel,
		d.MoodLevel, d.WaterML, d.StepsCount, waterGoalML, stepsGoal,
	)
	if d.ReadinessScore == 0 {
		d.ReadinessScore = score
	}
	d.ReadinessLabel = label
	d.ReadinessAdvice = advice
}

func (r *Repository) ListWorkouts(ctx context.Context, userID int64, sport, workoutType, q string) ([]models.WorkoutLog, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return nil, err
	}

	var conds []string
	var args []any
	conds = append(conds, "user_id = ?")
	args = append(args, userID)

	if !isAllFilter(sport) {
		conds = append(conds, "LOWER(sport) LIKE ?")
		args = append(args, "%"+strings.ToLower(NormalizePersian(sport))+"%")
	}
	if !isAllFilter(workoutType) {
		conds = append(conds, "workout_type = ?")
		args = append(args, strings.TrimSpace(workoutType))
	}
	if trimmedQ := NormalizePersian(q); trimmedQ != "" {
		like := "%" + strings.ToLower(trimmedQ) + "%"
		conds = append(conds, "(LOWER(title) LIKE ? OR LOWER(sport) LIKE ? OR LOWER(segment_name) LIKE ? OR LOWER(notes) LIKE ?)")
		args = append(args, like, like, like, like)
	}

	query := `
		SELECT id, user_id, workout_type, COALESCE(training_mode, 'endurance_gps'), telemetry_session_id,
		       title, sport, date_label, recorded_at,
		       duration_sec, distance_km, elevation_gain_m, calories_kcal,
		       avg_pace_sec_per_km, avg_hr, max_hr, cadence, rpe,
		       feeling_label, gear_name, segment_name,
		       tabata_config_json, hr_zones_json, splits_json, route_points_json,
		       kudos_count, kudos_given, notes
		FROM workout_logs
		WHERE ` + strings.Join(conds, " AND ") + `
		ORDER BY recorded_at DESC, id DESC`

	rows, err := r.db.QueryContext(ctx, query, args...)
	if err != nil {
		return nil, fmt.Errorf("list workouts: %w", err)
	}
	defer rows.Close()

	workouts := make([]models.WorkoutLog, 0)
	for rows.Next() {
		w, err := scanWorkout(rows)
		if err != nil {
			return nil, fmt.Errorf("scan workout: %w", err)
		}
		workouts = append(workouts, w)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate workouts: %w", err)
	}
	return workouts, nil
}

func (r *Repository) GetWorkoutByID(ctx context.Context, userID, workoutID int64) (models.WorkoutLog, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.WorkoutLog{}, err
	}
	row := r.db.QueryRowContext(ctx, `
		SELECT id, user_id, workout_type, COALESCE(training_mode, 'endurance_gps'), telemetry_session_id,
		       title, sport, date_label, recorded_at,
		       duration_sec, distance_km, elevation_gain_m, calories_kcal,
		       avg_pace_sec_per_km, avg_hr, max_hr, cadence, rpe,
		       feeling_label, gear_name, segment_name,
		       tabata_config_json, hr_zones_json, splits_json, route_points_json,
		       kudos_count, kudos_given, notes
		FROM workout_logs
		WHERE id = ? AND user_id = ?`, workoutID, userID,
	)
	w, err := scanWorkout(row)
	if errors.Is(err, sql.ErrNoRows) {
		return models.WorkoutLog{}, ErrNotFound
	}
	if err != nil {
		return models.WorkoutLog{}, fmt.Errorf("get workout by id: %w", err)
	}
	return w, nil
}

func (r *Repository) CreateWorkout(ctx context.Context, userID int64, req models.CreateWorkoutRequest) (models.WorkoutLog, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.WorkoutLog{}, err
	}
	hp, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.WorkoutLog{}, err
	}

	title := NormalizePersian(req.Title)
	if title == "" {
		return models.WorkoutLog{}, fmt.Errorf("%w: عنوان تمرین الزامی است", ErrValidation)
	}
	sport := NormalizePersian(req.Sport)
	if sport == "" {
		return models.WorkoutLog{}, fmt.Errorf("%w: نام رشته ورزشی الزامی است", ErrValidation)
	}
	if req.DurationSec <= 0 {
		return models.WorkoutLog{}, fmt.Errorf("%w: مدت زمان تمرین باید بیشتر از صفر ثانیه باشد", ErrValidation)
	}
	if req.DistanceKM < 0 {
		return models.WorkoutLog{}, fmt.Errorf("%w: مسافت نمی‌تواند منفی باشد", ErrValidation)
	}
	if req.ElevationGainM < 0 {
		return models.WorkoutLog{}, fmt.Errorf("%w: میزان صعود نمی‌تواند منفی باشد", ErrValidation)
	}
	if req.CaloriesKCAL < 0 {
		return models.WorkoutLog{}, fmt.Errorf("%w: کالری نمی‌تواند منفی باشد", ErrValidation)
	}

	rpe := req.RPE
	if rpe == 0 {
		rpe = 6
	}
	if rpe < 1 || rpe > 10 {
		return models.WorkoutLog{}, fmt.Errorf("%w: شدت ادراک‌شده (RPE) باید بین ۱ تا ۱۰ باشد", ErrValidation)
	}

	workoutType := strings.TrimSpace(req.WorkoutType)
	if workoutType == "" {
		switch {
		case req.TabataConfig != nil:
			workoutType = "tabata_hiit"
		case len(req.RoutePoints) > 0 || req.DistanceKM > 0:
			workoutType = "gps_endurance"
		default:
			workoutType = "studio"
		}
	}

	trainingMode := strings.TrimSpace(req.TrainingMode)
	if trainingMode == "" {
		switch workoutType {
		case "tabata_hiit":
			trainingMode = models.TrainingModeHIITTabata
		case "recovery":
			trainingMode = models.TrainingModeMobilityRecovery
		default:
			trainingMode = models.TrainingModeEnduranceGPS
		}
	} else if !models.IsValidTrainingMode(trainingMode) {
		return models.WorkoutLog{}, fmt.Errorf("%w: حالت تمرینی معتبر نیست", ErrValidation)
	}

	recordedAt := strings.TrimSpace(req.RecordedAt)
	now := time.Now().UTC()
	var parsedRec time.Time
	if recordedAt == "" {
		parsedRec = now
		recordedAt = now.Format("2006-01-02 15:04:05")
	} else {
		parsedRec, err = parseFlexibleTime(recordedAt)
		if err != nil {
			return models.WorkoutLog{}, fmt.Errorf("%w: فرمت زمان ثبت تمرین معتبر نیست", ErrValidation)
		}
		recordedAt = parsedRec.UTC().Format("2006-01-02 15:04:05")
	}

	dateLabel := NormalizePersian(req.DateLabel)
	if dateLabel == "" {
		dateLabel = JalaliDateLabel(parsedRec)
	}

	distanceKM := math.Round(req.DistanceKM*100) / 100
	avgPace := req.AvgPaceSecPerKM
	if avgPace == 0 && distanceKM > 0 {
		avgPace = int(math.Round(float64(req.DurationSec) / distanceKM))
	}

	calories := req.CaloriesKCAL
	if calories == 0 {
		calories = EstimateCaloriesMET(sport, req.DurationSec, hp.WeightKG, rpe)
	}

	avgHR := req.AvgHR
	maxHR := req.MaxHR
	if avgHR == 0 {
		avgHR = hp.RestingHR + int(math.Round(float64(hp.MaxHR-hp.RestingHR)*(0.45+float64(rpe)*0.045)))
	}
	if maxHR == 0 {
		maxHR = minInt(hp.MaxHR, avgHR+16)
	}

	feeling := NormalizePersian(req.FeelingLabel)
	if feeling == "" {
		switch {
		case rpe >= 8:
			feeling = "پرفشار و انفجاری"
		case rpe >= 5:
			feeling = "پرقدرت"
		default:
			feeling = "آرام و ریکاوری"
		}
	}

	hrZones := req.HRZones
	if len(hrZones) == 0 {
		hrZones = SynthesizeHRZones(hp.RestingHR, hp.MaxHR, req.DurationSec, rpe, workoutType)
	}
	splits := req.Splits
	if len(splits) == 0 {
		splits = SynthesizeSplits(req.DurationSec, distanceKM, req.ElevationGainM, avgPace, avgHR, req.TabataConfig)
	}
	routePoints := req.RoutePoints
	if routePoints == nil {
		routePoints = []models.RoutePoint{}
	}

	tabataJSON := "{}"
	if req.TabataConfig != nil {
		if req.TabataConfig.Exercises == nil {
			req.TabataConfig.Exercises = []string{}
		}
		b, err := json.Marshal(req.TabataConfig)
		if err != nil {
			return models.WorkoutLog{}, fmt.Errorf("encode tabata config: %w", err)
		}
		tabataJSON = string(b)
	}
	zonesBytes, err := json.Marshal(hrZones)
	if err != nil {
		return models.WorkoutLog{}, fmt.Errorf("encode hr zones: %w", err)
	}
	splitsBytes, err := json.Marshal(splits)
	if err != nil {
		return models.WorkoutLog{}, fmt.Errorf("encode splits: %w", err)
	}
	routeBytes, err := json.Marshal(routePoints)
	if err != nil {
		return models.WorkoutLog{}, fmt.Errorf("encode route points: %w", err)
	}

	res, err := r.db.ExecContext(ctx, `
		INSERT INTO workout_logs (
			user_id, workout_type, training_mode, telemetry_session_id,
			title, sport, date_label, recorded_at,
			duration_sec, distance_km, elevation_gain_m, calories_kcal,
			avg_pace_sec_per_km, avg_hr, max_hr, cadence, rpe,
			feeling_label, gear_name, segment_name,
			tabata_config_json, hr_zones_json, splits_json, route_points_json,
			kudos_count, kudos_given, notes
		) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 0, 0, ?)`,
		userID, workoutType, trainingMode, req.TelemetrySessionID,
		title, sport, dateLabel, recordedAt,
		req.DurationSec, distanceKM, req.ElevationGainM, calories,
		avgPace, avgHR, maxHR, req.Cadence, rpe,
		feeling, NormalizePersian(req.GearName), NormalizePersian(req.SegmentName),
		tabataJSON, string(zonesBytes), string(splitsBytes), string(routeBytes),
		NormalizePersian(req.Notes),
	)
	if err != nil {
		return models.WorkoutLog{}, fmt.Errorf("insert workout log: %w", err)
	}

	id, err := res.LastInsertId()
	if err != nil {
		return models.WorkoutLog{}, fmt.Errorf("read inserted workout id: %w", err)
	}
	return r.GetWorkoutByID(ctx, userID, id)
}

func (r *Repository) ToggleWorkoutKudos(ctx context.Context, userID, workoutID int64) (models.ToggleKudosResponse, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.ToggleKudosResponse{}, err
	}

	tx, err := r.db.BeginTx(ctx, nil)
	if err != nil {
		return models.ToggleKudosResponse{}, fmt.Errorf("begin toggle kudos tx: %w", err)
	}
	defer func() { _ = tx.Rollback() }()

	var kudosCount, kudosGiven int
	err = tx.QueryRowContext(ctx, `
		SELECT kudos_count, kudos_given
		FROM workout_logs
		WHERE id = ? AND user_id = ?`, workoutID, userID,
	).Scan(&kudosCount, &kudosGiven)
	if errors.Is(err, sql.ErrNoRows) {
		return models.ToggleKudosResponse{}, ErrNotFound
	}
	if err != nil {
		return models.ToggleKudosResponse{}, fmt.Errorf("lookup workout for kudos: %w", err)
	}

	nextGiven := 1
	nextCount := kudosCount + 1
	msg := "تشویق (Kudos) برای این تمرین ثبت شد."
	if kudosGiven == 1 {
		nextGiven = 0
		nextCount = maxInt(0, kudosCount-1)
		msg = "تشویق این تمرین برداشته شد."
	}

	if _, err := tx.ExecContext(ctx, `
		UPDATE workout_logs
		SET kudos_given = ?, kudos_count = ?
		WHERE id = ? AND user_id = ?`,
		nextGiven, nextCount, workoutID, userID,
	); err != nil {
		return models.ToggleKudosResponse{}, fmt.Errorf("update workout kudos: %w", err)
	}

	if err := tx.Commit(); err != nil {
		return models.ToggleKudosResponse{}, fmt.Errorf("commit toggle kudos tx: %w", err)
	}

	return models.ToggleKudosResponse{
		WorkoutID:  workoutID,
		KudosGiven: nextGiven == 1,
		KudosCount: nextCount,
		Message:    msg,
	}, nil
}

func (r *Repository) ListTabataPresets(ctx context.Context, userID int64) ([]models.TabataPreset, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return nil, err
	}

	rows, err := r.db.QueryContext(ctx, `
		SELECT id, user_id, title, subtitle, sport_focus,
		       prepare_sec, work_sec, rest_sec, rounds, cycles, cycle_rest_sec,
		       exercises_json, estimated_kcal, created_at
		FROM tabata_presets
		WHERE user_id IS NULL OR user_id = ?
		ORDER BY CASE WHEN user_id IS NULL THEN 0 ELSE 1 END, id ASC`, userID,
	)
	if err != nil {
		return nil, fmt.Errorf("list tabata presets: %w", err)
	}
	defer rows.Close()

	presets := make([]models.TabataPreset, 0)
	for rows.Next() {
		p, err := scanTabataPreset(rows)
		if err != nil {
			return nil, fmt.Errorf("scan tabata preset: %w", err)
		}
		presets = append(presets, p)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate tabata presets: %w", err)
	}
	return presets, nil
}

func (r *Repository) CreateTabataPreset(ctx context.Context, userID int64, req models.CreateTabataPresetRequest) (models.TabataPreset, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.TabataPreset{}, err
	}
	hp, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.TabataPreset{}, err
	}

	title := NormalizePersian(req.Title)
	if title == "" {
		return models.TabataPreset{}, fmt.Errorf("%w: عنوان برنامه تاباتا الزامی است", ErrValidation)
	}
	if req.WorkSec <= 0 || req.WorkSec > 600 {
		return models.TabataPreset{}, fmt.Errorf("%w: زمان فعالیت هر راند باید بین ۱ تا ۶۰۰ ثانیه باشد", ErrValidation)
	}
	if req.RestSec < 0 || req.RestSec > 600 {
		return models.TabataPreset{}, fmt.Errorf("%w: زمان استراحت بین راندها معتبر نیست", ErrValidation)
	}
	if req.PrepareSec < 0 || req.PrepareSec > 120 {
		return models.TabataPreset{}, fmt.Errorf("%w: زمان آماده‌سازی باید بین ۰ تا ۱۲۰ ثانیه باشد", ErrValidation)
	}
	if req.Rounds < 1 || req.Rounds > 50 {
		return models.TabataPreset{}, fmt.Errorf("%w: تعداد راندها باید بین ۱ تا ۵۰ باشد", ErrValidation)
	}
	if req.Cycles < 1 || req.Cycles > 20 {
		return models.TabataPreset{}, fmt.Errorf("%w: تعداد چرخه‌ها باید بین ۱ تا ۲۰ باشد", ErrValidation)
	}
	if req.CycleRestSec < 0 || req.CycleRestSec > 600 {
		return models.TabataPreset{}, fmt.Errorf("%w: استراحت بین چرخه‌ها معتبر نیست", ErrValidation)
	}

	sportFocus := NormalizePersian(req.SportFocus)
	if sportFocus == "" {
		sportFocus = "HIIT"
	}
	exercises := normalizeUniqueStrings(req.Exercises)
	if len(exercises) == 0 {
		exercises = []string{"برپی", "اسکات پرشی", "کوهنوردی", "زانوبلند"}
	}
	exBytes, err := json.Marshal(exercises)
	if err != nil {
		return models.TabataPreset{}, fmt.Errorf("encode tabata preset exercises: %w", err)
	}

	totalSec := ComputeTabataTotalSec(req.PrepareSec, req.WorkSec, req.RestSec, req.Rounds, req.Cycles, req.CycleRestSec)
	estKCAL := req.EstimatedKCAL
	if estKCAL <= 0 {
		estKCAL = EstimateCaloriesMET(sportFocus, totalSec, hp.WeightKG, 8)
	}

	res, err := r.db.ExecContext(ctx, `
		INSERT INTO tabata_presets (
			user_id, title, subtitle, sport_focus,
			prepare_sec, work_sec, rest_sec, rounds, cycles, cycle_rest_sec,
			exercises_json, estimated_kcal
		) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)`,
		userID, title, NormalizePersian(req.Subtitle), sportFocus,
		req.PrepareSec, req.WorkSec, req.RestSec, req.Rounds, req.Cycles, req.CycleRestSec,
		string(exBytes), estKCAL,
	)
	if err != nil {
		return models.TabataPreset{}, fmt.Errorf("insert tabata preset: %w", err)
	}

	id, err := res.LastInsertId()
	if err != nil {
		return models.TabataPreset{}, fmt.Errorf("read tabata preset id: %w", err)
	}

	row := r.db.QueryRowContext(ctx, `
		SELECT id, user_id, title, subtitle, sport_focus,
		       prepare_sec, work_sec, rest_sec, rounds, cycles, cycle_rest_sec,
		       exercises_json, estimated_kcal, created_at
		FROM tabata_presets WHERE id = ?`, id,
	)
	preset, err := scanTabataPreset(row)
	if err != nil {
		return models.TabataPreset{}, fmt.Errorf("load created tabata preset: %w", err)
	}
	return preset, nil
}

func (r *Repository) GetPerformanceDashboard(ctx context.Context, userID int64, rangeParam string) (models.PerformanceDashboardResponse, error) {
	if err := r.ensureStarterPerformanceData(ctx, userID); err != nil {
		return models.PerformanceDashboardResponse{}, err
	}

	normalizedRange, days, err := parseDashboardRange(rangeParam)
	if err != nil {
		return models.PerformanceDashboardResponse{}, err
	}

	hp, err := r.loadHealthProfile(ctx, userID)
	if err != nil {
		return models.PerformanceDashboardResponse{}, err
	}

	dailyLogs, err := r.loadDailyLogsSince(ctx, userID, days, hp.DailyWaterGoalML, hp.DailyStepsGoal)
	if err != nil {
		return models.PerformanceDashboardResponse{}, err
	}
	var latestLog models.DailyHealthLog
	if len(dailyLogs) > 0 {
		latestLog = dailyLogs[0]
	} else {
		now := time.Now().UTC()
		score, label, advice := ComputeReadiness(7.5, 4, 2, 2, 4, 2000, 8000, hp.DailyWaterGoalML, hp.DailyStepsGoal)
		latestLog = models.DailyHealthLog{
			UserID:          userID,
			LogDate:         now.Format("2006-01-02"),
			DateLabel:       JalaliDateLabel(now),
			WeightKG:        hp.WeightKG,
			SleepHours:      7.5,
			SleepQuality:    4,
			WaterML:         2000,
			StepsCount:      8000,
			MoodLevel:       4,
			SorenessLevel:   2,
			StressLevel:     2,
			RestingHR:       hp.RestingHR,
			ReadinessScore:  score,
			ReadinessLabel:  label,
			ReadinessAdvice: advice,
		}
	}

	allWorkouts, err := r.ListWorkouts(ctx, userID, "", "", "")
	if err != nil {
		return models.PerformanceDashboardResponse{}, err
	}

	now := time.Now().UTC()
	cutoffRange := now.AddDate(0, 0, -(days - 1)).Format("2006-01-02")
	cutoffWeek := now.AddDate(0, 0, -6).Format("2006-01-02")

	rangeWorkouts := make([]models.WorkoutLog, 0, len(allWorkouts))
	workoutsByDate := make(map[string][]models.WorkoutLog)
	for _, w := range allWorkouts {
		wDate := workoutDateKey(w.RecordedAt)
		if wDate != "" {
			workoutsByDate[wDate] = append(workoutsByDate[wDate], w)
		}
		if wDate == "" || wDate >= cutoffRange {
			rangeWorkouts = append(rangeWorkouts, w)
		}
	}

	dailyByDate := make(map[string]models.DailyHealthLog, len(dailyLogs))
	for _, dl := range dailyLogs {
		dailyByDate[dl.LogDate] = dl
	}

	dailySeries := make([]models.DailySeriesPoint, 0, days)
	for offset := days - 1; offset >= 0; offset-- {
		dt := now.AddDate(0, 0, -offset)
		dateKey := dt.Format("2006-01-02")
		pt := models.DailySeriesPoint{
			Date:      dateKey,
			DateLabel: JalaliDateLabel(dt),
			WeightKG:  hp.WeightKG,
			RestingHR: hp.RestingHR,
		}
		if dl, ok := dailyByDate[dateKey]; ok {
			pt.ReadinessScore = dl.ReadinessScore
			pt.SleepHours = dl.SleepHours
			pt.WaterML = dl.WaterML
			pt.StepsCount = dl.StepsCount
			pt.WeightKG = dl.WeightKG
			pt.RestingHR = dl.RestingHR
		}
		for _, w := range workoutsByDate[dateKey] {
			pt.DistanceKM = math.Round((pt.DistanceKM+w.DistanceKM)*100) / 100
			pt.ActiveMinutes += int(math.Round(float64(w.DurationSec) / 60.0))
			pt.CaloriesKCAL += w.CaloriesKCAL
			pt.WorkoutsCount++
		}
		dailySeries = append(dailySeries, pt)
	}

	weeklySummary := buildWeeklySummary(hp, dailyLogs, allWorkouts, cutoffWeek, now)
	sportBreakdown := buildSportBreakdown(rangeWorkouts)
	personalRecords := buildPersonalRecords(allWorkouts)

	recentLimit := 10
	if len(rangeWorkouts) < recentLimit {
		recentLimit = len(rangeWorkouts)
	}
	recentWorkouts := rangeWorkouts[:recentLimit]

	presets, err := r.ListTabataPresets(ctx, userID)
	if err != nil {
		return models.PerformanceDashboardResponse{}, err
	}

	return models.PerformanceDashboardResponse{
		Range:           normalizedRange,
		HealthProfile:   hp,
		LatestDailyLog:  latestLog,
		DailyLogs:       dailyLogs,
		WeeklySummary:   weeklySummary,
		DailySeries:     dailySeries,
		SportBreakdown:  sportBreakdown,
		PersonalRecords: personalRecords,
		RecentWorkouts:  recentWorkouts,
		TabataPresets:   presets,
	}, nil
}

func (r *Repository) loadDailyLogsSince(ctx context.Context, userID int64, days, waterGoalML, stepsGoal int) ([]models.DailyHealthLog, error) {
	cutoff := time.Now().UTC().AddDate(0, 0, -(days - 1)).Format("2006-01-02")
	rows, err := r.db.QueryContext(ctx, `
		SELECT id, user_id, log_date, date_label, weight_kg, sleep_hours, sleep_quality,
		       water_ml, steps_count, mood_level, soreness_level, stress_level,
		       resting_hr, readiness_score, notes, created_at
		FROM daily_health_logs
		WHERE user_id = ? AND log_date >= ?
		ORDER BY log_date DESC`, userID, cutoff,
	)
	if err != nil {
		return nil, fmt.Errorf("list daily health logs: %w", err)
	}
	defer rows.Close()

	logs := make([]models.DailyHealthLog, 0)
	for rows.Next() {
		var d models.DailyHealthLog
		if err := rows.Scan(
			&d.ID, &d.UserID, &d.LogDate, &d.DateLabel, &d.WeightKG, &d.SleepHours, &d.SleepQuality,
			&d.WaterML, &d.StepsCount, &d.MoodLevel, &d.SorenessLevel, &d.StressLevel,
			&d.RestingHR, &d.ReadinessScore, &d.Notes, &d.CreatedAt,
		); err != nil {
			return nil, fmt.Errorf("scan daily health log: %w", err)
		}
		enrichDailyLog(&d, waterGoalML, stepsGoal)
		logs = append(logs, d)
	}
	if err := rows.Err(); err != nil {
		return nil, fmt.Errorf("iterate daily health logs: %w", err)
	}
	return logs, nil
}

func buildWeeklySummary(hp models.HealthProfile, dailyLogs []models.DailyHealthLog, workouts []models.WorkoutLog, cutoffWeek string, now time.Time) models.WeeklySummary {
	var distKM float64
	var activeSec, calories, elevGain, workoutCount int
	activeDates := make(map[string]struct{})
	for _, w := range workouts {
		wDate := workoutDateKey(w.RecordedAt)
		if wDate != "" {
			activeDates[wDate] = struct{}{}
		}
		if wDate == "" || wDate >= cutoffWeek {
			distKM += w.DistanceKM
			activeSec += w.DurationSec
			calories += w.CaloriesKCAL
			elevGain += w.ElevationGainM
			workoutCount++
		}
	}

	readinessSum, readinessCount := 0, 0
	for _, dl := range dailyLogs {
		if dl.LogDate != "" {
			activeDates[dl.LogDate] = struct{}{}
		}
		if dl.LogDate >= cutoffWeek {
			readinessSum += dl.ReadinessScore
			readinessCount++
		}
	}

	avgReadiness := 80
	if readinessCount > 0 {
		avgReadiness = int(math.Round(float64(readinessSum) / float64(readinessCount)))
	}

	streak := 0
	for offset := 0; offset < 30; offset++ {
		d := now.AddDate(0, 0, -offset).Format("2006-01-02")
		if _, ok := activeDates[d]; ok {
			streak++
		} else if offset > 0 {
			break
		}
	}

	activeMin := int(math.Round(float64(activeSec) / 60.0))
	distGoal := hp.WeeklyDistanceGoalKM
	if distGoal <= 0 {
		distGoal = 25.0
	}
	minGoal := hp.WeeklyActiveMinutesGoal
	if minGoal <= 0 {
		minGoal = 240
	}

	return models.WeeklySummary{
		DistanceKM:               math.Round(distKM*100) / 100,
		DistanceGoalKM:           distGoal,
		DistanceProgressPct:      clampInt(int(math.Round((distKM/distGoal)*100)), 0, 100),
		ActiveMinutes:            activeMin,
		ActiveMinutesGoal:        minGoal,
		ActiveMinutesProgressPct: clampInt(int(math.Round((float64(activeMin)/float64(minGoal))*100)), 0, 100),
		WorkoutsCount:            workoutCount,
		CaloriesKCAL:             calories,
		ElevationGainM:           elevGain,
		AvgReadinessScore:        avgReadiness,
		CurrentStreakDays:        streak,
	}
}

func buildSportBreakdown(workouts []models.WorkoutLog) []models.SportBreakdownItem {
	if len(workouts) == 0 {
		return []models.SportBreakdownItem{}
	}
	type agg struct {
		count    int
		totalSec int
		distKM   float64
		kcal     int
	}
	grouped := make(map[string]*agg)
	totalSecAll := 0
	for _, w := range workouts {
		entry, ok := grouped[w.Sport]
		if !ok {
			entry = &agg{}
			grouped[w.Sport] = entry
		}
		entry.count++
		entry.totalSec += w.DurationSec
		entry.distKM += w.DistanceKM
		entry.kcal += w.CaloriesKCAL
		totalSecAll += w.DurationSec
	}

	items := make([]models.SportBreakdownItem, 0, len(grouped))
	for sport, g := range grouped {
		pct := 0
		if totalSecAll > 0 {
			pct = int(math.Round(float64(g.totalSec) * 100.0 / float64(totalSecAll)))
		}
		items = append(items, models.SportBreakdownItem{
			Sport:         sport,
			WorkoutsCount: g.count,
			TotalMinutes:  int(math.Round(float64(g.totalSec) / 60.0)),
			DistanceKM:    math.Round(g.distKM*100) / 100,
			CaloriesKCAL:  g.kcal,
			Percent:       pct,
		})
	}
	sort.Slice(items, func(i, j int) bool {
		if items[i].TotalMinutes != items[j].TotalMinutes {
			return items[i].TotalMinutes > items[j].TotalMinutes
		}
		return items[i].Sport < items[j].Sport
	})
	for i := range items {
		items[i].ColorHex = sportPalette[i%len(sportPalette)]
	}
	return items
}

func buildPersonalRecords(workouts []models.WorkoutLog) []models.PersonalRecord {
	if len(workouts) == 0 {
		return []models.PersonalRecord{}
	}
	var maxDist, maxDur, maxElev, maxCal, bestPace *models.WorkoutLog
	for i := range workouts {
		w := &workouts[i]
		if w.DistanceKM > 0 && (maxDist == nil || w.DistanceKM > maxDist.DistanceKM) {
			maxDist = w
		}
		if maxDur == nil || w.DurationSec > maxDur.DurationSec {
			maxDur = w
		}
		if w.ElevationGainM > 0 && (maxElev == nil || w.ElevationGainM > maxElev.ElevationGainM) {
			maxElev = w
		}
		if maxCal == nil || w.CaloriesKCAL > maxCal.CaloriesKCAL {
			maxCal = w
		}
		if w.AvgPaceSecPerKM > 0 && strings.Contains(w.Sport, "دویدن") {
			if bestPace == nil || w.AvgPaceSecPerKM < bestPace.AvgPaceSecPerKM {
				bestPace = w
			}
		}
	}

	records := make([]models.PersonalRecord, 0, 5)
	if maxDist != nil {
		id := maxDist.ID
		records = append(records, PersonalRecordFromFloat("max_distance", "بیشترین مسافت", maxDist.DistanceKM, "کیلومتر", maxDist.Sport, maxDist.DateLabel, &id))
	}
	if bestPace != nil {
		id := bestPace.ID
		records = append(records, models.PersonalRecord{
			Key:        "fastest_pace",
			Title:      "سریع‌ترین پیس دویدن",
			ValueLabel: formatPaceLabel(bestPace.AvgPaceSecPerKM),
			Sport:      bestPace.Sport,
			DateLabel:  bestPace.DateLabel,
			WorkoutID:  &id,
		})
	}
	if maxElev != nil {
		id := maxElev.ID
		records = append(records, models.PersonalRecord{
			Key:        "max_elevation",
			Title:      "بیشترین صعود ارتفاعی",
			ValueLabel: ToPersianDigits(strconv.Itoa(maxElev.ElevationGainM)) + " متر",
			Sport:      maxElev.Sport,
			DateLabel:  maxElev.DateLabel,
			WorkoutID:  &id,
		})
	}
	if maxDur != nil {
		id := maxDur.ID
		mins := int(math.Round(float64(maxDur.DurationSec) / 60.0))
		records = append(records, models.PersonalRecord{
			Key:        "longest_duration",
			Title:      "طولانی‌ترین جلسه تمرین",
			ValueLabel: ToPersianDigits(strconv.Itoa(mins)) + " دقیقه",
			Sport:      maxDur.Sport,
			DateLabel:  maxDur.DateLabel,
			WorkoutID:  &id,
		})
	}
	if maxCal != nil {
		id := maxCal.ID
		records = append(records, models.PersonalRecord{
			Key:        "max_calories",
			Title:      "بیشترین کالری‌سوزی",
			ValueLabel: ToPersianDigits(strconv.Itoa(maxCal.CaloriesKCAL)) + " کیلوکالری",
			Sport:      maxCal.Sport,
			DateLabel:  maxCal.DateLabel,
			WorkoutID:  &id,
		})
	}
	return records
}

func PersonalRecordFromFloat(key, title string, val float64, unit, sport, dateLabel string, workoutID *int64) models.PersonalRecord {
	formatted := strings.TrimRight(strings.TrimRight(fmt.Sprintf("%.2f", val), "0"), ".")
	return models.PersonalRecord{
		Key:        key,
		Title:      title,
		ValueLabel: ToPersianDigits(formatted) + " " + unit,
		Sport:      sport,
		DateLabel:  dateLabel,
		WorkoutID:  workoutID,
	}
}

func formatPaceLabel(secPerKM int) string {
	if secPerKM <= 0 {
		return "—"
	}
	mins := secPerKM / 60
	secs := secPerKM % 60
	return ToPersianDigits(fmt.Sprintf("%d:%02d", mins, secs)) + " / کیلومتر"
}

func scanWorkout(s rowScanner) (models.WorkoutLog, error) {
	var w models.WorkoutLog
	var telemetryID sql.NullInt64
	var tabataJSON, zonesJSON, splitsJSON, routeJSON string
	var kudosGivenInt int

	if err := s.Scan(
		&w.ID, &w.UserID, &w.WorkoutType, &w.TrainingMode, &telemetryID,
		&w.Title, &w.Sport, &w.DateLabel, &w.RecordedAt,
		&w.DurationSec, &w.DistanceKM, &w.ElevationGainM, &w.CaloriesKCAL,
		&w.AvgPaceSecPerKM, &w.AvgHR, &w.MaxHR, &w.Cadence, &w.RPE,
		&w.FeelingLabel, &w.GearName, &w.SegmentName,
		&tabataJSON, &zonesJSON, &splitsJSON, &routeJSON,
		&w.KudosCount, &kudosGivenInt, &w.Notes,
	); err != nil {
		return models.WorkoutLog{}, err
	}

	if telemetryID.Valid {
		val := telemetryID.Int64
		w.TelemetrySessionID = &val
	}
	w.KudosGiven = kudosGivenInt == 1
	w.TabataConfig = decodeTabataConfig(tabataJSON)
	w.HRZones = decodeHRZones(zonesJSON)
	w.Splits = decodeWorkoutSplits(splitsJSON)
	w.RoutePoints = decodeRoutePoints(routeJSON)
	return w, nil
}

func scanTabataPreset(s rowScanner) (models.TabataPreset, error) {
	var p models.TabataPreset
	var uid sql.NullInt64
	var exercisesJSON string
	if err := s.Scan(
		&p.ID, &uid, &p.Title, &p.Subtitle, &p.SportFocus,
		&p.PrepareSec, &p.WorkSec, &p.RestSec, &p.Rounds, &p.Cycles, &p.CycleRestSec,
		&exercisesJSON, &p.EstimatedKCAL, &p.CreatedAt,
	); err != nil {
		return models.TabataPreset{}, err
	}
	if uid.Valid {
		v := uid.Int64
		p.UserID = &v
		p.IsSystem = false
	} else {
		p.IsSystem = true
	}
	p.Exercises = decodeStringSlice(exercisesJSON)
	p.TotalSec = ComputeTabataTotalSec(p.PrepareSec, p.WorkSec, p.RestSec, p.Rounds, p.Cycles, p.CycleRestSec)
	return p, nil
}

func decodeTabataConfig(raw string) *models.TabataConfig {
	trimmed := strings.TrimSpace(raw)
	if trimmed == "" || trimmed == "{}" || trimmed == "null" {
		return nil
	}
	var cfg models.TabataConfig
	if err := json.Unmarshal([]byte(trimmed), &cfg); err != nil {
		return nil
	}
	if cfg.Rounds == 0 && cfg.WorkSec == 0 && cfg.Cycles == 0 && len(cfg.Exercises) == 0 {
		return nil
	}
	if cfg.Exercises == nil {
		cfg.Exercises = []string{}
	}
	return &cfg
}

func decodeHRZones(raw string) []models.HRZoneBand {
	if strings.TrimSpace(raw) == "" {
		return []models.HRZoneBand{}
	}
	var out []models.HRZoneBand
	if err := json.Unmarshal([]byte(raw), &out); err != nil || out == nil {
		return []models.HRZoneBand{}
	}
	return out
}

func decodeWorkoutSplits(raw string) []models.WorkoutSplit {
	if strings.TrimSpace(raw) == "" {
		return []models.WorkoutSplit{}
	}
	var out []models.WorkoutSplit
	if err := json.Unmarshal([]byte(raw), &out); err != nil || out == nil {
		return []models.WorkoutSplit{}
	}
	return out
}

func decodeRoutePoints(raw string) []models.RoutePoint {
	if strings.TrimSpace(raw) == "" {
		return []models.RoutePoint{}
	}
	var out []models.RoutePoint
	if err := json.Unmarshal([]byte(raw), &out); err != nil || out == nil {
		return []models.RoutePoint{}
	}
	return out
}

func parseDashboardRange(raw string) (string, int, error) {
	cleaned := strings.ToLower(strings.TrimSpace(raw))
	switch cleaned {
	case "", "30d":
		return "30d", 30, nil
	case "7d":
		return "7d", 7, nil
	case "90d":
		return "90d", 90, nil
	default:
		return "", 0, fmt.Errorf("%w: بازه زمانی باید یکی از مقادیر 7d، 30d یا 90d باشد", ErrValidation)
	}
}

func parseFlexibleTime(raw string) (time.Time, error) {
	layouts := []string{
		time.RFC3339,
		"2006-01-02 15:04:05",
		"2006-01-02T15:04:05",
		"2006-01-02",
	}
	for _, layout := range layouts {
		if t, err := time.Parse(layout, raw); err == nil {
			return t, nil
		}
	}
	return time.Time{}, errors.New("invalid time")
}

func workoutDateKey(recordedAt string) string {
	trimmed := strings.TrimSpace(recordedAt)
	if len(trimmed) >= 10 {
		candidate := trimmed[:10]
		if _, err := time.Parse("2006-01-02", candidate); err == nil {
			return candidate
		}
	}
	return ""
}

func clampInt(v, minV, maxV int) int {
	if v < minV {
		return minV
	}
	if v > maxV {
		return maxV
	}
	return v
}

func maxInt(a, b int) int {
	if a > b {
		return a
	}
	return b
}

func minInt(a, b int) int {
	if a < b {
		return a
	}
	return b
}
