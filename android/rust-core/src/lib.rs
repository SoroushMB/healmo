use std::collections::BTreeMap;

use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jdouble, jint, jstring, JNI_FALSE, JNI_TRUE};
use jni::JNIEnv;
use serde::{Deserialize, Serialize};
use serde_json::Value;

const PERSIAN_DIGITS: [char; 10] = ['۰', '۱', '۲', '۳', '۴', '۵', '۶', '۷', '۸', '۹'];

/// Converts ASCII (`0-9`) and Eastern Arabic (`٠-٩`) digits into Persian digits (`۰-۹`).
pub fn format_persian_digits(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    for ch in input.chars() {
        match ch {
            '0'..='9' => {
                let idx = (ch as usize) - ('0' as usize);
                out.push(PERSIAN_DIGITS[idx]);
            }
            '\u{0660}'..='\u{0669}' => {
                let idx = (ch as usize) - 0x0660;
                out.push(PERSIAN_DIGITS[idx]);
            }
            _ => out.push(ch),
        }
    }
    out
}

/// Converts Persian (`۰-۹`) and Eastern Arabic (`٠-٩`) digits into ASCII (`0-9`).
pub fn to_ascii_digits(input: &str) -> String {
    let mut out = String::with_capacity(input.len());
    for ch in input.chars() {
        match ch {
            '\u{06F0}'..='\u{06F9}' => {
                let d = ((ch as u32) - 0x06F0) as u8 + b'0';
                out.push(d as char);
            }
            '\u{0660}'..='\u{0669}' => {
                let d = ((ch as u32) - 0x0660) as u8 + b'0';
                out.push(d as char);
            }
            _ => out.push(ch),
        }
    }
    out
}

/// Normalizes Arabic/Persian variants (`ي` -> `ی`, `ك` -> `ک`) and trims whitespace.
pub fn normalize_persian_text(input: &str) -> String {
    input
        .trim()
        .replace('\u{064A}', "\u{06CC}")
        .replace('\u{0643}', "\u{06A9}")
        .replace('\u{200F}', "")
}

/// Formats an integer Toman amount with Persian thousands separators (`٬`) and digits.
pub fn format_toman(amount: i32, suffix: &str) -> String {
    if amount <= 0 {
        return "رایگان".to_string();
    }
    let digits = amount.to_string();
    let len = digits.len();
    let mut grouped = String::with_capacity(len + len / 3);
    for (idx, ch) in digits.chars().enumerate() {
        if idx > 0 && (len - idx) % 3 == 0 {
            grouped.push('٬');
        }
        let d = (ch as usize) - ('0' as usize);
        grouped.push(PERSIAN_DIGITS[d]);
    }
    if suffix.is_empty() {
        format!("{grouped} تومان")
    } else {
        format!("{grouped} تومان{suffix}")
    }
}

/// Normalizes an OTP input string (ASCII/Persian/Arabic digits) into up to 4 ASCII digits.
pub fn normalize_otp_code(input: &str) -> String {
    let ascii = to_ascii_digits(input);
    ascii
        .chars()
        .filter(|c| c.is_ascii_digit())
        .take(4)
        .collect()
}

/// Validates an email address according to practical RFC-compatible rules.
pub fn validate_email(email: &str) -> bool {
    let trimmed = email.trim();
    if trimmed.is_empty() || trimmed.len() > 254 || trimmed.contains(char::is_whitespace) {
        return false;
    }

    let mut parts = trimmed.split('@');
    let local = match parts.next() {
        Some(p) if !p.is_empty() && p.len() <= 64 => p,
        _ => return false,
    };
    let domain = match parts.next() {
        Some(p) if !p.is_empty() && p.len() <= 253 => p,
        _ => return false,
    };
    if parts.next().is_some() {
        return false;
    }

    if local.starts_with('.') || local.ends_with('.') || local.contains("..") {
        return false;
    }
    if !local
        .chars()
        .all(|c| c.is_ascii_alphanumeric() || "!#$%&'*+/=?^_`{|}~.-".contains(c))
    {
        return false;
    }

    if domain.starts_with('.')
        || domain.ends_with('.')
        || domain.contains("..")
        || !domain.contains('.')
    {
        return false;
    }

    let labels: Vec<&str> = domain.split('.').collect();
    if labels.len() < 2 {
        return false;
    }
    for (idx, label) in labels.iter().enumerate() {
        if label.is_empty()
            || label.len() > 63
            || label.starts_with('-')
            || label.ends_with('-')
            || !label.chars().all(|c| c.is_ascii_alphanumeric() || c == '-')
        {
            return false;
        }
        if idx == labels.len() - 1 && (label.len() < 2 || label.chars().all(|c| c.is_ascii_digit())) {
            return false;
        }
    }

    true
}

#[derive(Debug, Clone, Serialize, Deserialize)]
struct OfferItem {
    #[serde(default)]
    id: Value,
    #[serde(default)]
    title: String,
    #[serde(default)]
    subtitle: Option<String>,
    #[serde(default)]
    description: String,
    #[serde(default)]
    sport: String,
    #[serde(default)]
    venue_name: Option<String>,
    #[serde(default)]
    city: Option<String>,
    #[serde(default)]
    match_percent: i32,
    #[serde(default)]
    discount_percent: i32,
    #[serde(default)]
    original_price_toman: i32,
    #[serde(default)]
    discounted_price_toman: i32,
    #[serde(default)]
    price_label: Option<String>,
    #[serde(default)]
    promo_code: String,
    #[serde(default)]
    badge_label: Option<String>,
    #[serde(default)]
    image_url: Option<String>,
    #[serde(default)]
    valid_until: Option<String>,
    #[serde(default)]
    venue_id: Option<i64>,
    #[serde(default)]
    activity_id: Option<i64>,
    #[serde(flatten)]
    extra: BTreeMap<String, Value>,
}

fn city_root(city: &str) -> String {
    let norm = normalize_persian_text(city);
    if let Some(pos) = norm.find('،').or_else(|| norm.find(',')) {
        norm[..pos].trim().to_string()
    } else {
        norm
    }
}

fn sport_family(sport: &str) -> &'static str {
    let s = normalize_persian_text(sport);
    if s.contains("پدل") || s.contains("تنیس") || s.contains("اسکواش") || s.contains("بدمینتون") {
        "racket"
    } else if s.contains("فوتسال") || s.contains("بسکتبال") || s.contains("والیبال") {
        "team"
    } else if s.contains("یوگا") || s.contains("پیلاتس") || s.contains("تندرستی") || s.contains("دویدن") {
        "wellness"
    } else {
        "other"
    }
}

fn time_keywords(preferred_time: &str) -> &'static [&'static str] {
    let norm = normalize_persian_text(preferred_time);
    if norm.contains("صبح") {
        &["صبح", "۰۷:", "۰۸:", "۰۹:", "۱۰:", "سحرخیز"]
    } else if norm.contains("عصر") {
        &["عصر", "۱۵:", "۱۶:", "۱۷:", "۱۸:"]
    } else if norm.contains("شب") {
        &["شب", "۱۹:", "۲۰:", "۲۱:", "۲۲:"]
    } else if norm.contains("آخر هفته") || norm.contains("پنج") || norm.contains("جمعه") {
        &["آخر هفته", "پنج‌شنبه", "پنجشنبه", "جمعه"]
    } else {
        &[]
    }
}

/// Scores, enriches, and sorts personalized offers based on user survey preferences.
pub fn score_customized_offers(
    preferred_sports_json: &str,
    city: &str,
    preferred_time: &str,
    items_json: &str,
) -> String {
    let mut offers: Vec<OfferItem> = match serde_json::from_str(items_json) {
        Ok(list) => list,
        Err(_) => return items_json.to_string(),
    };

    let preferred_sports: Vec<String> = match serde_json::from_str::<Vec<String>>(preferred_sports_json) {
        Ok(list) => list.into_iter().map(|s| normalize_persian_text(&s)).filter(|s| !s.is_empty()).collect(),
        Err(_) => preferred_sports_json
            .split(['،', ','])
            .map(normalize_persian_text)
            .filter(|s| !s.is_empty())
            .collect(),
    };

    let norm_city = normalize_persian_text(city);
    let root_city = city_root(&norm_city);
    let t_keywords = time_keywords(preferred_time);

    for offer in &mut offers {
        let offer_sport = normalize_persian_text(&offer.sport);
        let offer_city = normalize_persian_text(offer.city.as_deref().unwrap_or(""));
        let haystack = normalize_persian_text(&format!(
            "{} {} {} {} {}",
            offer.title,
            offer.subtitle.as_deref().unwrap_or(""),
            offer.description,
            offer.badge_label.as_deref().unwrap_or(""),
            offer.valid_until.as_deref().unwrap_or("")
        ));

        let mut score: i32 = 58;

        // 1. Preferred sport match
        if !preferred_sports.is_empty() {
            let exact_match = preferred_sports.iter().any(|pref| {
                offer_sport == *pref || offer_sport.contains(pref) || pref.contains(&offer_sport)
            });
            if exact_match {
                score += 26;
            } else {
                let offer_fam = sport_family(&offer_sport);
                let fam_match = preferred_sports
                    .iter()
                    .any(|pref| sport_family(pref) == offer_fam && offer_fam != "other");
                if fam_match {
                    score += 12;
                }
            }
        } else {
            score += 12;
        }

        // 2. City & neighborhood affinity
        if !norm_city.is_empty() && !offer_city.is_empty() {
            if offer_city == norm_city || offer_city.contains(&norm_city) || norm_city.contains(&offer_city) {
                score += 11;
            } else if !root_city.is_empty() && offer_city.contains(&root_city) {
                score += 6;
            }
        }

        // 3. Preferred time affinity
        if !t_keywords.is_empty() && t_keywords.iter().any(|kw| haystack.contains(kw)) {
            score += 8;
        }

        // 4. Discount attractiveness
        score += (offer.discount_percent / 4).clamp(0, 6);

        // Blend with any backend-provided score while guaranteeing personalized re-ranking
        let final_score = if offer.match_percent > 0 {
            ((score * 2 + offer.match_percent) / 3).clamp(64, 99)
        } else {
            score.clamp(64, 99)
        };
        offer.match_percent = final_score;

        if offer
            .price_label
            .as_deref()
            .map(str::trim)
            .unwrap_or("")
            .is_empty()
            && offer.discounted_price_toman > 0
        {
            offer.price_label = Some(format_toman(offer.discounted_price_toman, ""));
        }

        if offer
            .badge_label
            .as_deref()
            .map(str::trim)
            .unwrap_or("")
            .is_empty()
        {
            let badge = if final_score >= 92 {
                format!("٪{} تطابق با سلیقه شما", format_persian_digits(&final_score.to_string()))
            } else if offer.discount_percent > 0 {
                format!("٪{} تخفیف ویژه", format_persian_digits(&offer.discount_percent.to_string()))
            } else {
                "پیشنهاد هوشمند هیلمو".to_string()
            };
            offer.badge_label = Some(badge);
        }
    }

    offers.sort_by(|a, b| {
        b.match_percent
            .cmp(&a.match_percent)
            .then_with(|| b.discount_percent.cmp(&a.discount_percent))
    });

    serde_json::to_string(&offers).unwrap_or_else(|_| items_json.to_string())
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct HrZone {
    pub zone: String,
    pub name: String,
    pub min_bpm: i32,
    pub max_bpm: i32,
    pub color_hex: String,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct HealthSnapshot {
    pub bmi: f64,
    pub bmi_category: String,
    pub bmr_kcal: i32,
    pub max_hr: i32,
    pub readiness_score: i32,
    pub readiness_label: String,
    pub readiness_advice: String,
    pub hr_zones: Vec<HrZone>,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct WorkoutLoadEstimate {
    pub calories_kcal: i32,
    pub trimp_score: i32,
}

#[derive(Debug, Clone, Serialize, Deserialize, PartialEq)]
pub struct LiveTelemetryAnalysis {
    pub g_force: f64,
    pub smoothed_hr: i32,
    pub hr_zone: String,
    pub cadence_spm: i32,
    pub strain_score: i32,
    pub calories_kcal: i32,
    pub impact_detected: bool,
    pub hr_alert: bool,
    pub safety_message: String,
}

/// Computes sports-science biometrics (BMI, BMR, Max HR, Readiness Score, Karvonen HR zones).
#[allow(clippy::too_many_arguments)]
pub fn compute_health_snapshot(
    weight_kg: f64,
    height_cm: f64,
    age: i32,
    gender: &str,
    resting_hr: i32,
    sleep_hours: f64,
    sleep_quality: i32,
    soreness: i32,
    stress: i32,
    steps: i32,
    water_ml: i32,
    water_goal_ml: i32,
) -> HealthSnapshot {
    let w = if weight_kg.is_finite() { weight_kg.clamp(30.0, 250.0) } else { 72.0 };
    let h = if height_cm.is_finite() { height_cm.clamp(100.0, 240.0) } else { 175.0 };
    let a = age.clamp(10, 100);
    let rhr = resting_hr.clamp(35, 130);
    let sleep_h = if sleep_hours.is_finite() { sleep_hours.clamp(0.0, 16.0) } else { 7.5 };
    let sq = sleep_quality.clamp(1, 5);
    let sor = soreness.clamp(1, 5);
    let str_lvl = stress.clamp(1, 5);
    let stp = steps.max(0);
    let w_ml = water_ml.max(0);
    let w_goal = water_goal_ml.max(500);

    let h_m = h / 100.0;
    let raw_bmi = w / (h_m * h_m);
    let bmi = (raw_bmi * 10.0).round() / 10.0;
    let bmi_category = if bmi < 18.5 {
        "کمبود وزن"
    } else if bmi < 25.0 {
        "وزن نرمال"
    } else if bmi < 30.0 {
        "اضافه‌وزن"
    } else {
        "چاقی"
    }
    .to_string();

    let g_norm = normalize_persian_text(gender).to_lowercase();
    let sex_offset = if g_norm.contains("زن") || g_norm.contains("خانم") || g_norm.contains("female") || g_norm == "f" {
        -161.0
    } else if g_norm.contains("مرد") || g_norm.contains("آقا") || g_norm.contains("male") || g_norm == "m" {
        5.0
    } else {
        -78.0
    };
    let bmr_kcal = (10.0 * w + 6.25 * h - 5.0 * (a as f64) + sex_offset).round().max(800.0) as i32;

    // Tanaka formula for maximal heart rate
    let max_hr = (208.0 - 0.7 * (a as f64)).round().clamp(120.0, 210.0) as i32;
    let hrr = (max_hr - rhr).max(30) as f64;

    let zone_specs = [
        ("Z1", "ریکاوری فعال", 0.50, 0.60, "#38BDF8"),
        ("Z2", "چربی‌سوزی و پایه", 0.60, 0.70, "#10B981"),
        ("Z3", "هوازی متعادل", 0.70, 0.80, "#C7F636"),
        ("Z4", "آستانه بی‌هوازی", 0.80, 0.90, "#F59E0B"),
        ("Z5", "حداکثر توان", 0.90, 1.00, "#EF4444"),
    ];
    let hr_zones = zone_specs
        .iter()
        .map(|(z, name, lo, hi, hex)| HrZone {
            zone: (*z).to_string(),
            name: (*name).to_string(),
            min_bpm: (rhr as f64 + hrr * lo).round() as i32,
            max_bpm: (rhr as f64 + hrr * hi).round() as i32,
            color_hex: (*hex).to_string(),
        })
        .collect();

    // Readiness score (0..100)
    let sleep_dur_pts = (32.0 - (sleep_h - 8.0).abs() * 6.5).clamp(0.0, 32.0);
    let sleep_qual_pts = ((sq as f64) / 5.0) * 20.0;
    let soreness_pts = (((6 - sor) as f64) / 5.0) * 18.0;
    let stress_pts = (((6 - str_lvl) as f64) / 5.0) * 15.0;
    let hydration_ratio = (w_ml as f64 / w_goal as f64).clamp(0.0, 1.0);
    let hydration_pts = hydration_ratio * 10.0;
    let steps_pts = ((stp as f64) / 8000.0).clamp(0.0, 1.0) * 5.0;
    let rhr_adj = if rhr <= 56 {
        3.0
    } else if rhr <= 65 {
        1.0
    } else if rhr >= 80 {
        -4.0
    } else {
        0.0
    };

    let readiness_score = (sleep_dur_pts + sleep_qual_pts + soreness_pts + stress_pts + hydration_pts + steps_pts + rhr_adj)
        .round()
        .clamp(0.0, 100.0) as i32;

    let readiness_label = if readiness_score >= 85 {
        "آمادگی اوج"
    } else if readiness_score >= 70 {
        "آمادگی مطلوب"
    } else if readiness_score >= 50 {
        "آمادگی متوسط"
    } else {
        "نیاز به ریکاوری"
    }
    .to_string();

    let readiness_advice = if readiness_score >= 85 {
        "بدن شما در بهترین وضعیت ریکاوری است؛ امروز برای تمرین پرفشار یا مسابقه کاملاً آماده‌اید."
    } else if sleep_h < 6.5 || sq <= 2 {
        "خواب دیشب کمتر از حد بهینه بوده است؛ شدت تمرین را متوسط نگه دارید و امشب زودتر بخوابید."
    } else if sor >= 4 {
        "کوفتگی عضلانی بالاست؛ یک جلسه ریکاوری فعال در ناحیه Z1 یا حرکات کششی توصیه می‌شود."
    } else if str_lvl >= 4 {
        "سطح استرس بالا گزارش شده است؛ تمرین هوازی ملایم یا یوگا و تنفس عمیق انتخاب بهتری است."
    } else if hydration_ratio < 0.65 {
        "آبرسانی بدن کافی نیست؛ پیش از شروع تمرین حداقل ۵۰۰ میلی‌لیتر آب بنوشید."
    } else if readiness_score >= 70 {
        "وضعیت بدنی متعادل و پایدار است؛ تمرین در ناحیه‌های Z2 و Z3 بازدهی بالایی خواهد داشت."
    } else {
        "امروز تمرین سبک تا متوسط همراه با گرم‌کردن کامل و توجه به ریکاوری را در اولویت قرار دهید."
    }
    .to_string();

    HealthSnapshot {
        bmi,
        bmi_category,
        bmr_kcal,
        max_hr,
        readiness_score,
        readiness_label,
        readiness_advice,
        hr_zones,
    }
}

/// Estimates workout energy expenditure (kcal) and training impulse (TRIMP) from sport, duration, weight, and RPE.
pub fn estimate_workout_load(sport: &str, duration_sec: i32, weight_kg: f64, rpe: i32) -> WorkoutLoadEstimate {
    let dur = duration_sec.max(0);
    if dur == 0 {
        return WorkoutLoadEstimate {
            calories_kcal: 0,
            trimp_score: 0,
        };
    }

    let w = if weight_kg.is_finite() { weight_kg.clamp(30.0, 250.0) } else { 72.0 };
    let rpe_c = rpe.clamp(1, 10);
    let norm = normalize_persian_text(sport).to_lowercase();

    let base_met = if norm.contains("تاباتا") || norm.contains("hiit") || norm.contains("اینتروال") {
        9.5
    } else if norm.contains("دویدن") || norm.contains("دو") || norm.contains("run") {
        9.0
    } else if norm.contains("فوتسال") || norm.contains("فوتبال") {
        8.5
    } else if norm.contains("بسکتبال") || norm.contains("اسکواش") {
        8.0
    } else if norm.contains("پدل") || norm.contains("تنیس") || norm.contains("بدمینتون") {
        7.0
    } else if norm.contains("والیبال") {
        5.5
    } else if norm.contains("پیلاتس") {
        4.0
    } else if norm.contains("یوگا") || norm.contains("تندرستی") || norm.contains("ریکاوری") {
        3.2
    } else {
        6.5
    };

    let rpe_factor = 0.65 + (rpe_c as f64) * 0.06;
    let calories_kcal = (base_met * rpe_factor * w * (dur as f64 / 3600.0))
        .round()
        .max(1.0) as i32;

    let duration_min = dur as f64 / 60.0;
    let hr_frac = (0.35 + (rpe_c as f64 / 10.0) * 0.58).clamp(0.35, 0.95);
    let trimp_score = (duration_min * hr_frac * 0.64 * (1.92 * hr_frac).exp())
        .round()
        .max(1.0) as i32;

    WorkoutLoadEstimate {
        calories_kcal,
        trimp_score,
    }
}

/// Analyzes real-time smartphone sensor telemetry for the 6 canonical training modes.
#[allow(clippy::too_many_arguments)]
pub fn analyze_live_telemetry(
    training_mode: &str,
    accel_x: f64,
    accel_y: f64,
    accel_z: f64,
    gyro_mag: f64,
    step_delta: i32,
    current_hr: i32,
    resting_hr: i32,
    max_hr: i32,
    safe_max_hr: i32,
    safe_max_g: f64,
    elapsed_sec: i32,
    weight_kg: f64,
) -> LiveTelemetryAnalysis {
    let mode = training_mode.trim().to_lowercase();
    let ax = if accel_x.is_finite() { accel_x } else { 0.0 };
    let ay = if accel_y.is_finite() { accel_y } else { 0.0 };
    let az = if accel_z.is_finite() { accel_z } else { 9.80665 };
    let gyro = if gyro_mag.is_finite() { gyro_mag.abs().clamp(0.0, 25.0) } else { 0.0 };
    let dur = elapsed_sec.max(0);
    let w = if weight_kg.is_finite() { weight_kg.clamp(30.0, 250.0) } else { 72.0 };

    let raw_accel_mag = (ax * ax + ay * ay + az * az).sqrt();
    let raw_g = if raw_accel_mag > 0.1 {
        raw_accel_mag / 9.80665
    } else {
        1.0
    };
    let g_force = ((raw_g.clamp(0.2, 20.0)) * 100.0).round() / 100.0;

    let rhr = resting_hr.clamp(35, 130);
    let mhr = max_hr.clamp((rhr + 40).max(120), 220);
    let hrr = (mhr - rhr).max(30) as f64;

    let mode_hr_offset = match mode.as_str() {
        "hiit_tabata" => 68.0,
        "endurance_gps" => 62.0,
        "racket_court" => 56.0,
        "strength_hypertrophy" => 44.0,
        "rehab_physio" => 32.0,
        "mobility_recovery" => 26.0,
        _ => 48.0,
    };
    let dynamic_motion_hr = ((g_force - 1.0).max(0.0) * 14.0 + gyro * 3.5).round() as i32;
    let smoothed_hr = if current_hr > 0 {
        current_hr.clamp(40, 220)
    } else {
        (rhr + mode_hr_offset as i32 + dynamic_motion_hr).clamp(45, mhr)
    };

    let hr_frac = ((smoothed_hr - rhr) as f64 / hrr).clamp(0.0, 1.15);
    let hr_zone = if hr_frac < 0.60 {
        "Z1"
    } else if hr_frac < 0.70 {
        "Z2"
    } else if hr_frac < 0.80 {
        "Z3"
    } else if hr_frac < 0.90 {
        "Z4"
    } else {
        "Z5"
    }
    .to_string();

    let steps = step_delta.max(0);
    let cadence_spm = if steps > 0 && dur > 0 {
        ((steps as f64 / (dur as f64 / 60.0)).round() as i32).clamp(0, 240)
    } else {
        0
    };

    let base_met = match mode.as_str() {
        "hiit_tabata" => 9.6,
        "endurance_gps" => 8.8,
        "racket_court" => 7.4,
        "strength_hypertrophy" => 6.0,
        "rehab_physio" => 3.5,
        "mobility_recovery" => 3.2,
        _ => 6.5,
    };
    let intensity_mult = 0.72 + hr_frac * 0.68;
    let calories_kcal = if dur == 0 {
        0
    } else {
        (base_met * intensity_mult * w * (dur as f64 / 3600.0))
            .round()
            .max(1.0) as i32
    };

    let dur_min = dur as f64 / 60.0;
    let g_load = ((g_force - 1.0).max(0.0) * 9.0).min(24.0);
    let gyro_load = (gyro * 2.5).min(12.0);
    let cardio_load = hr_frac * 55.0 + (dur_min * 0.45).min(25.0);
    let strain_score = (cardio_load + g_load + gyro_load).round().clamp(0.0, 100.0) as i32;

    let impact_threshold = if safe_max_g.is_finite() && safe_max_g > 0.5 {
        safe_max_g.min(3.5)
    } else if mode == "rehab_physio" {
        1.8
    } else {
        3.5
    };
    let impact_detected = g_force > impact_threshold;

    let hr_ceiling = if safe_max_hr > 0 {
        safe_max_hr.clamp(70, 220)
    } else if mode == "rehab_physio" {
        135
    } else {
        ((mhr as f64) * 0.95).round() as i32
    };
    let hr_alert = smoothed_hr > hr_ceiling;

    let g_str = format_persian_digits(&format!("{:.2}", g_force)).replace('.', "٫");
    let ceiling_str = format_persian_digits(&hr_ceiling.to_string());
    let safety_message = if impact_detected && hr_alert {
        format!(
            "هشدار فوری: ضربه شدید ({g_str}G) و عبور ضربان قلب از سقف مجاز ({ceiling_str})؛ تمرین را متوقف کنید."
        )
    } else if impact_detected {
        format!(
            "هشدار ضربه ناگهانی ({g_str}G): احتمال فشار یا آسیب مفصلی — وضعیت بدن را بررسی کنید."
        )
    } else if hr_alert && mode == "rehab_physio" {
        format!(
            "هشدار بازتوانی: ضربان قلب از سقف ایمن پزشک ({ceiling_str}) عبور کرد؛ شدت تمرین را کاهش دهید."
        )
    } else if hr_alert {
        format!(
            "هشدار ضربان قلب بالا: ضربان از آستانه ایمن ({ceiling_str}) فراتر رفت؛ کمی استراحت کنید."
        )
    } else if mode == "rehab_physio" {
        "وضعیت بازتوانی ایمن است؛ ضربان قلب و شتاب حرکتی در محدوده مجاز پزشک قرار دارد.".to_string()
    } else {
        "پایش سنسورها پایدار است؛ ضربان قلب و فشار تمرینی در محدوده مطلوب قرار دارد.".to_string()
    };

    LiveTelemetryAnalysis {
        g_force,
        smoothed_hr,
        hr_zone,
        cadence_spm,
        strain_score,
        calories_kcal,
        impact_detected,
        hr_alert,
        safety_message,
    }
}

fn read_jstring(env: &mut JNIEnv, input: JString) -> Option<String> {
    if input.is_null() {
        return None;
    }
    env.get_string(&input).ok().map(|s| s.into())
}

fn make_jstring(env: &mut JNIEnv, value: &str) -> jstring {
    match env.new_string(value) {
        Ok(s) => s.into_raw(),
        Err(_) => std::ptr::null_mut(),
    }
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_formatPersianDigits(
    mut env: JNIEnv,
    _class: JClass,
    input: JString,
) -> jstring {
    let text = read_jstring(&mut env, input).unwrap_or_default();
    let formatted = format_persian_digits(&text);
    make_jstring(&mut env, &formatted)
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_formatToman(
    mut env: JNIEnv,
    _class: JClass,
    amount: jint,
    suffix: JString,
) -> jstring {
    let suffix_str = read_jstring(&mut env, suffix).unwrap_or_default();
    let formatted = format_toman(amount, &suffix_str);
    make_jstring(&mut env, &formatted)
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_normalizeOtpCode(
    mut env: JNIEnv,
    _class: JClass,
    input: JString,
) -> jstring {
    let text = read_jstring(&mut env, input).unwrap_or_default();
    let normalized = normalize_otp_code(&text);
    make_jstring(&mut env, &normalized)
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_validateEmail(
    mut env: JNIEnv,
    _class: JClass,
    email: JString,
) -> jboolean {
    let text = read_jstring(&mut env, email).unwrap_or_default();
    if validate_email(&text) {
        JNI_TRUE
    } else {
        JNI_FALSE
    }
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_scoreCustomizedOffers(
    mut env: JNIEnv,
    _class: JClass,
    preferred_sports_json: JString,
    city: JString,
    preferred_time: JString,
    items_json: JString,
) -> jstring {
    let sports = read_jstring(&mut env, preferred_sports_json).unwrap_or_default();
    let city_str = read_jstring(&mut env, city).unwrap_or_default();
    let time_str = read_jstring(&mut env, preferred_time).unwrap_or_default();
    let items = read_jstring(&mut env, items_json).unwrap_or_else(|| "[]".to_string());
    let result = score_customized_offers(&sports, &city_str, &time_str, &items);
    make_jstring(&mut env, &result)
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_computeHealthSnapshot(
    mut env: JNIEnv,
    _class: JClass,
    weight_kg: jdouble,
    height_cm: jdouble,
    age: jint,
    gender: JString,
    resting_hr: jint,
    sleep_hours: jdouble,
    sleep_quality: jint,
    soreness: jint,
    stress: jint,
    steps: jint,
    water_ml: jint,
    water_goal_ml: jint,
) -> jstring {
    let gender_str = read_jstring(&mut env, gender).unwrap_or_else(|| "مرد".to_string());
    let snapshot = compute_health_snapshot(
        weight_kg,
        height_cm,
        age,
        &gender_str,
        resting_hr,
        sleep_hours,
        sleep_quality,
        soreness,
        stress,
        steps,
        water_ml,
        water_goal_ml,
    );
    let json = serde_json::to_string(&snapshot).unwrap_or_else(|_| "{}".to_string());
    make_jstring(&mut env, &json)
}

#[no_mangle]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_estimateWorkoutLoad(
    mut env: JNIEnv,
    _class: JClass,
    sport: JString,
    duration_sec: jint,
    weight_kg: jdouble,
    rpe: jint,
) -> jstring {
    let sport_str = read_jstring(&mut env, sport).unwrap_or_default();
    let est = estimate_workout_load(&sport_str, duration_sec, weight_kg, rpe);
    let json = serde_json::to_string(&est).unwrap_or_else(|_| "{}".to_string());
    make_jstring(&mut env, &json)
}

#[no_mangle]
#[allow(clippy::too_many_arguments)]
pub extern "system" fn Java_com_healmo_app_rust_HealmoRustBridge_analyzeLiveTelemetry(
    mut env: JNIEnv,
    _class: JClass,
    training_mode: JString,
    accel_x: jdouble,
    accel_y: jdouble,
    accel_z: jdouble,
    gyro_mag: jdouble,
    step_delta: jint,
    current_hr: jint,
    resting_hr: jint,
    max_hr: jint,
    safe_max_hr: jint,
    safe_max_g: jdouble,
    elapsed_sec: jint,
    weight_kg: jdouble,
) -> jstring {
    let mode_str = read_jstring(&mut env, training_mode).unwrap_or_else(|| "endurance_gps".to_string());
    let analysis = analyze_live_telemetry(
        &mode_str,
        accel_x,
        accel_y,
        accel_z,
        gyro_mag,
        step_delta,
        current_hr,
        resting_hr,
        max_hr,
        safe_max_hr,
        safe_max_g,
        elapsed_sec,
        weight_kg,
    );
    let json = serde_json::to_string(&analysis).unwrap_or_else(|_| "{}".to_string());
    make_jstring(&mut env, &json)
}

#[cfg(test)]
mod tests {
    use super::*;

    #[test]
    fn test_format_persian_digits() {
        assert_eq!(format_persian_digits("2026/11/27 19:30"), "۲۰۲۶/۱۱/۲۷ ۱۹:۳۰");
        assert_eq!(format_persian_digits("٠١٢٣٤٥٦٧٨٩"), "۰۱۲۳۴۵۶۷۸۹");
        assert_eq!(format_persian_digits("هیلمو 42%"), "هیلمو ۴۲%");
    }

    #[test]
    fn test_format_toman() {
        assert_eq!(format_toman(0, " / نفر"), "رایگان");
        assert_eq!(format_toman(-500, ""), "رایگان");
        assert_eq!(format_toman(280000, " / نفر"), "۲۸۰٬۰۰۰ تومان / نفر");
        assert_eq!(format_toman(1250000, ""), "۱٬۲۵۰٬۰۰۰ تومان");
        assert_eq!(format_toman(950, ""), "۹۵۰ تومان");
    }

    #[test]
    fn test_normalize_otp_code() {
        assert_eq!(normalize_otp_code("۱۲۳۴"), "1234");
        assert_eq!(normalize_otp_code(" ٠۹-۳۸ 7 "), "0938");
        assert_eq!(normalize_otp_code("ab1c2d3e4f5"), "1234");
        assert_eq!(normalize_otp_code("۴۲"), "42");
    }

    #[test]
    fn test_validate_email() {
        assert!(validate_email("arman@healmo.ir"));
        assert!(validate_email("  user.name+sports@club.co.uk  "));
        assert!(!validate_email(""));
        assert!(!validate_email("invalid-email"));
        assert!(!validate_email("user@.com"));
        assert!(!validate_email("user@domain"));
        assert!(!validate_email("user name@healmo.ir"));
        assert!(!validate_email("user@domain..com"));
    }

    #[test]
    fn test_score_customized_offers_prioritizes_user_preferences() {
        let items = r#"[
            {
                "id": 1,
                "title": "سانس فوتسال شبانه نیاوران",
                "description": "بازی سالن سرپوشیده",
                "sport": "فوتسال",
                "city": "تهران، نیاوران",
                "match_percent": 75,
                "discount_percent": 15,
                "original_price_toman": 400000,
                "discounted_price_toman": 340000,
                "promo_code": "FUTSAL15"
            },
            {
                "id": 2,
                "title": "آفر ویژه پدل صبحگاهی سعادت‌آباد",
                "description": "پکیج سانس صبح در مجموعه سعادت‌آباد",
                "sport": "پدل",
                "city": "تهران، سعادت‌آباد",
                "match_percent": 80,
                "discount_percent": 25,
                "original_price_toman": 850000,
                "discounted_price_toman": 637500,
                "promo_code": "PADEL25"
            }
        ]"#;

        let out = score_customized_offers(
            r#"["پدل"]"#,
            "تهران، سعادت‌آباد",
            "صبحگاهی",
            items,
        );
        let parsed: Vec<OfferItem> = serde_json::from_str(&out).expect("valid json output");
        assert_eq!(parsed.len(), 2);
        assert_eq!(parsed[0].promo_code, "PADEL25");
        assert!(parsed[0].match_percent > parsed[1].match_percent);
        assert!(parsed[0].price_label.as_deref().unwrap_or("").contains("تومان"));
    }

    #[test]
    fn test_score_customized_offers_handles_invalid_json_gracefully() {
        let bad = "not-json";
        assert_eq!(
            score_customized_offers("[]", "تهران", "صبحگاهی", bad),
            "not-json"
        );
    }

    #[test]
    fn test_compute_health_snapshot_metrics_and_zones() {
        let snap = compute_health_snapshot(
            75.0,
            178.0,
            28,
            "مرد",
            56,
            8.0,
            5,
            1,
            1,
            8500,
            2500,
            2500,
        );
        // BMI: 75 / 1.78^2 = 23.67 -> 23.7
        assert!((snap.bmi - 23.7).abs() < 0.05);
        assert_eq!(snap.bmi_category, "وزن نرمال");
        // BMR: 750 + 1112.5 - 140 + 5 = 1727.5 -> 1728
        assert_eq!(snap.bmr_kcal, 1728);
        // Max HR: 208 - 0.7*28 = 188.4 -> 188
        assert_eq!(snap.max_hr, 188);
        assert_eq!(snap.readiness_score, 100);
        assert_eq!(snap.readiness_label, "آمادگی اوج");
        assert_eq!(snap.hr_zones.len(), 5);
        assert_eq!(snap.hr_zones[0].zone, "Z1");
        assert_eq!(snap.hr_zones[4].zone, "Z5");
        assert!(snap.hr_zones[0].min_bpm < snap.hr_zones[0].max_bpm);
        assert_eq!(snap.hr_zones[4].max_bpm, snap.max_hr);

        let low = compute_health_snapshot(
            95.0,
            170.0,
            40,
            "زن",
            84,
            4.5,
            1,
            5,
            5,
            1000,
            500,
            2500,
        );
        assert_eq!(low.bmi_category, "چاقی");
        assert!(low.readiness_score < 50);
        assert_eq!(low.readiness_label, "نیاز به ریکاوری");
    }

    #[test]
    fn test_estimate_workout_load_calories_and_trimp() {
        let tabata = estimate_workout_load("تاباتا", 1200, 75.0, 9);
        assert!(tabata.calories_kcal > 200);
        assert!(tabata.trimp_score > 40);

        let yoga = estimate_workout_load("یوگا و تندرستی", 3600, 65.0, 4);
        assert!(yoga.calories_kcal > 150 && yoga.calories_kcal < 300);
        assert!(yoga.trimp_score > 0 && yoga.trimp_score < tabata.trimp_score * 2);

        let zero = estimate_workout_load("پدل", 0, 75.0, 6);
        assert_eq!(zero.calories_kcal, 0);
        assert_eq!(zero.trimp_score, 0);
    }

    #[test]
    fn test_analyze_live_telemetry_normal_training() {
        let res = analyze_live_telemetry(
            "endurance_gps",
            1.2,
            0.8,
            11.4,
            1.4,
            165,
            148,
            58,
            188,
            0,
            0.0,
            60,
            75.0,
        );
        assert!(res.g_force > 1.0 && res.g_force < 1.5);
        assert_eq!(res.smoothed_hr, 148);
        assert_eq!(res.hr_zone, "Z2");
        assert_eq!(res.cadence_spm, 165);
        assert!(res.calories_kcal > 5);
        assert!((20..=90).contains(&res.strain_score));
        assert!(!res.impact_detected);
        assert!(!res.hr_alert);
        assert!(res.safety_message.contains("پایدار"));
    }

    #[test]
    fn test_analyze_live_telemetry_impact_spike_over_3_5g() {
        let res = analyze_live_telemetry(
            "racket_court",
            24.5,
            22.0,
            20.5,
            4.2,
            210,
            166,
            60,
            188,
            0,
            0.0,
            120,
            74.0,
        );
        assert!(res.g_force > 3.5);
        assert!(res.impact_detected);
        assert!(!res.hr_alert);
        assert!(res.safety_message.contains("ضربه"));
    }

    #[test]
    fn test_analyze_live_telemetry_rehab_physio_hr_ceiling_alert() {
        let res = analyze_live_telemetry(
            "rehab_physio",
            0.5,
            0.5,
            9.8,
            0.6,
            80,
            146,
            60,
            188,
            135,
            1.8,
            90,
            74.0,
        );
        assert!(!res.impact_detected);
        assert!(res.hr_alert);
        assert!(res.safety_message.contains("بازتوانی"));
        assert!(res.safety_message.contains("۱۳۵"));
    }
}
