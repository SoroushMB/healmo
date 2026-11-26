use std::collections::BTreeMap;

use jni::objects::{JClass, JString};
use jni::sys::{jboolean, jint, jstring, JNI_FALSE, JNI_TRUE};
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
}
