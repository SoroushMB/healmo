-- Healmo (هیلمو) Idempotent Persian Seed Data

INSERT INTO users (
    id, email, full_name, city, bio, avatar_url, banner_url,
    onboarding_completed, preferred_sports_json, goal, preferred_time, level_label, weekly_frequency
)
VALUES (
    1,
    'arman@healmo.ir',
    'آرمان کاظمی',
    'تهران، سعادت‌آباد',
    'هفته‌ای دو بار بازی می‌کنم. عاشق پدل دو نفره و تمرینات گروهی در هیلمو.',
    '/images/avatar-user.jpg',
    '/images/profile-skyline.svg',
    1,
    '["پدل","فوتسال"]',
    'ورزش گروهی و نشاط روزانه',
    'عصرگاهی',
    'متوسط',
    3
)
ON CONFLICT(id) DO NOTHING;

-- Ensure pre-migration user #1 receives auth and survey defaults without overwriting later edits.
UPDATE users
SET
    email = 'arman@healmo.ir',
    onboarding_completed = 1,
    preferred_sports_json = CASE WHEN preferred_sports_json = '[]' OR preferred_sports_json = '' THEN '["پدل","فوتسال"]' ELSE preferred_sports_json END,
    goal = CASE WHEN goal = '' THEN 'ورزش گروهی و نشاط روزانه' ELSE goal END,
    preferred_time = CASE WHEN preferred_time = '' THEN 'عصرگاهی' ELSE preferred_time END,
    level_label = CASE WHEN level_label = '' THEN 'متوسط' ELSE level_label END,
    weekly_frequency = CASE WHEN weekly_frequency <= 0 THEN 3 ELSE weekly_frequency END
WHERE id = 1 AND (email IS NULL OR email = '');

INSERT INTO user_stats (user_id, matches_played, hours_on_court, on_time_rate, no_show_rate)
VALUES (1, 18, 27, 92, 1)
ON CONFLICT(user_id) DO NOTHING;

INSERT INTO badges (id, slug, title, description, icon_name, color_hex, requirement)
VALUES
    (1, 'streak-3-weeks', 'استمرار ۳ هفته‌ای', 'شرکت در حداقل دو فعالیت ورزشی طی سه هفته پیاپی', 'flame', '#F97316', '۳ هفته فعالیت مداوم'),
    (2, 'early-bird', 'سحرخیز', 'ثبت پنج حضور در تمرین‌ها و بازی‌های پیش از ساعت ۹ صبح', 'sun', '#EAB308', '۵ جلسه صبحگاهی'),
    (3, 'zero-no-shows', 'بدون غیبت', 'حضور به‌موقع در ۱۵ رویداد متوالی بدون لغو لحظه‌آخری', 'shield-check', '#8B5CF6', '۱۵ حضور بدون غیبت'),
    (4, 'padel-regular', 'بازیکن ثابت پدل', 'ثبت ۲۰ مسابقه پدل دونفره در زمین‌های مختلف تهران', 'trophy', '#A3E635', '۲۰ بازی پدل'),
    (5, 'club-captain', 'پایه باشگاه', 'عضویت فعال در سه باشگاه ورزشی و شرکت در تمرین‌های گروهی', 'users', '#38BDF8', 'عضویت در ۳ باشگاه'),
    (6, 'court-host', 'میزبان فعال', 'میزبانی پنج رویداد ورزشی با امتیاز رضایت بالای ۴.۵', 'sparkles', '#EC4899', 'میزبانی ۵ رویداد')
ON CONFLICT(id) DO NOTHING;

INSERT INTO user_badges (user_id, badge_id, earned_at)
VALUES
    (1, 1, '۱۴۰۵/۰۸/۲۴'),
    (1, 2, '۱۴۰۵/۰۸/۱۰'),
    (1, 3, '۱۴۰۵/۰۹/۰۱')
ON CONFLICT(user_id, badge_id) DO NOTHING;

INSERT INTO activities (
    id, title, sport, date_label, time_label, venue_name, city,
    price_toman, price_label, participants_count, max_participants,
    level_label, host_user_id, host_name, image_url, description, is_featured
)
VALUES
    (
        1,
        'بازی دوستانه پدل دونفره',
        'پدل',
        'دوشنبه ۱۲ آذر',
        '۱۹:۰۰ تا ۲۰:۳۰',
        'مجموعه پدل و تنیس سعادت‌آباد',
        'تهران، سعادت‌آباد',
        280000,
        '۲۸۰٬۰۰۰ تومان / نفر',
        3,
        4,
        'سطح متوسط',
        1,
        'آرمان کاظمی',
        '/images/activity-padel.svg',
        'بازی دو ست کامل پدل در زمین روباز با توپ نو و گرم‌کردن ۱۰ دقیقه‌ای.',
        1
    ),
    (
        2,
        'تمرین صبحگاهی موبیلیتی و یوگا',
        'یوگا و تندرستی',
        'سه‌شنبه ۱۳ آذر',
        '۰۷:۳۰ تا ۰۸:۳۰',
        'استودیو تندرستی آرامش شهرک غرب',
        'تهران، شهرک غرب',
        190000,
        '۱۹۰٬۰۰۰ تومان / نفر',
        8,
        12,
        'همه سطوح',
        NULL,
        'سارا شریفی',
        '/images/activity-wellness.jpg',
        'جلسه کششی و تنفسی برای بهبود انعطاف مفاصل پیش از شروع روز کاری.',
        1
    ),
    (
        3,
        'رقابت سه‌ست پدل عصرگاهی',
        'پدل',
        'چهارشنبه ۱۴ آذر',
        '۱۸:۰۰ تا ۱۹:۳۰',
        'استادیوم روباز پدل انقلاب',
        'تهران، سئول',
        320000,
        '۳۲۰٬۰۰۰ تومان / نفر',
        2,
        4,
        'سطح پیشرفته',
        NULL,
        'کسری رفیعی',
        '/images/activity-padel.svg',
        'بازی پرسرعت برای بازیکنان مسلط به ضربات شیشه و والی.',
        1
    ),
    (
        4,
        'فوتسال دوستانه ۶ به ۶',
        'فوتسال',
        'پنج‌شنبه ۱۵ آذر',
        '۲۰:۰۰ تا ۲۱:۳۰',
        'مجموعه ورزشی ارم نیاوران',
        'تهران، نیاوران',
        210000,
        '۲۱۰٬۰۰۰ تومان / نفر',
        10,
        12,
        'همه سطوح',
        NULL,
        'نیما فرهادی',
        '/images/activity-wellness.jpg',
        'نوبت ۹۰ دقیقه‌ای در سالن سرپوشیده همراه با جلیقه تیمی.',
        1
    ),
    (
        5,
        'تمرین گروهی پیلاتس و هسته بدن',
        'پیلاتس',
        'جمعه ۱۶ آذر',
        '۱۰:۰۰ تا ۱۱:۰۰',
        'استودیو حرکت و تندرستی الهیه',
        'تهران، الهیه',
        240000,
        '۲۴۰٬۰۰۰ تومان / نفر',
        6,
        10,
        'مقدماتی تا متوسط',
        NULL,
        'مهسا توکلی',
        '/images/activity-wellness.jpg',
        'تمرین کنترل‌محور روی مت با تمرکز بر ثبات ستون فقرات و تعادل.',
        0
    ),
    (
        6,
        'مینی‌تورنمنت پدل آخر هفته',
        'پدل',
        'جمعه ۱۶ آذر',
        '۱۶:۰۰ تا ۱۸:۰۰',
        'پدل کلاب فرمانیه',
        'تهران، فرمانیه',
        350000,
        '۳۵۰٬۰۰۰ تومان / نفر',
        6,
        8,
        'سطح متوسط',
        NULL,
        'پویا زندی',
        '/images/activity-padel.svg',
        'دورهمی چرخشی به سبک آمریکانو با چهار تیم و ثبت امتیاز در جدول.',
        1
    )
ON CONFLICT(id) DO NOTHING;

INSERT INTO activity_participants (activity_id, user_id)
VALUES (1, 1)
ON CONFLICT(activity_id, user_id) DO NOTHING;

INSERT INTO venues (
    id, name, city, neighborhood, address, distance_km, distance_label,
    rating, reviews_count, price_from_toman, price_label,
    sports_json, facilities_json, available_slots_json,
    image_url, is_featured, open_hours, description
)
VALUES
    (
        1,
        'مجموعه پدل و تنیس سعادت‌آباد',
        'تهران، سعادت‌آباد',
        'سعادت‌آباد',
        'بلوار دریا، نبش خیابان مطهری شمالی، پلاک ۱۴',
        1.2,
        '۱.۲ کیلومتر',
        4.8,
        124,
        850000,
        'شروع از ۸۵۰٬۰۰۰ تومان / ساعت',
        '["پدل","تنیس"]',
        '["پارکینگ اختصاصی","رختکن و دوش","کافه ورزشی","اجاره راکت"]',
        '["۰۸:۰۰ - ۰۹:۳۰","۱۰:۰۰ - ۱۱:۳۰","۱۶:۰۰ - ۱۷:۳۰","۱۸:۰۰ - ۱۹:۳۰","۲۰:۰۰ - ۲۱:۳۰"]',
        '/images/venue-stadium.svg',
        1,
        '۰۷:۰۰ تا ۲۳:۳۰',
        'چهار زمین استاندارد پدل با چمن موندو و نورپردازی بدون سایه.'
    ),
    (
        2,
        'باشگاه سرپوشیده تندرستی شهرک غرب',
        'تهران، شهرک غرب',
        'شهرک غرب',
        'بلوار دادمان، خیابان درختی، مجتمع ورزشی میلاد',
        2.4,
        '۲.۴ کیلومتر',
        4.6,
        89,
        420000,
        'شروع از ۴۲۰٬۰۰۰ تومان / ساعت',
        '["فوتسال","بسکتبال","والیبال"]',
        '["کفپوش پارکت","تهویه مطبوع","بوفه","پارکینگ"]',
        '["۰۹:۰۰ - ۱۰:۳۰","۱۵:۰۰ - ۱۶:۳۰","۱۷:۰۰ - ۱۸:۳۰","۱۹:۰۰ - ۲۰:۳۰","۲۱:۰۰ - ۲۲:۳۰"]',
        '/images/venue-indoor.svg',
        1,
        '۰۸:۰۰ تا ۲۳:۰۰',
        'سالن چندمنظوره با کفپوش استاندارد و سیستم تهویه تازه.'
    ),
    (
        3,
        'مرکز ورزشی کاج ونک',
        'تهران، ونک',
        'ونک',
        'میدان ونک، خیابان ملاصدرا، کوچه پردیس، پلاک ۸',
        4.1,
        '۴.۱ کیلومتر',
        4.7,
        106,
        780000,
        'شروع از ۷۸۰٬۰۰۰ تومان / ساعت',
        '["پدل","بدمینتون","اسکواش"]',
        '["دوش و کمد هوشمند","فروشگاه تجهیزات","کافی‌شاپ"]',
        '["۰۷:۳۰ - ۰۹:۰۰","۱۲:۰۰ - ۱۳:۳۰","۱۶:۳۰ - ۱۸:۰۰","۱۸:۳۰ - ۲۰:۰۰","۲۰:۳۰ - ۲۲:۰۰"]',
        '/images/venue-center.jpg',
        1,
        '۰۷:۰۰ تا ۲۳:۰۰',
        'مجموعه راکتی سرپوشیده با سه زمین اسکواش و دو زمین پدل سقف‌بلند.'
    ),
    (
        4,
        'استادیوم روباز پدل انقلاب',
        'تهران، سئول',
        'سئول',
        'بزرگراه نیایش، خیابان سئول، ورودی جنوبی مجموعه ورزشی',
        3.5,
        '۳.۵ کیلومتر',
        4.9,
        215,
        950000,
        'شروع از ۹۵۰٬۰۰۰ تومان / ساعت',
        '["پدل","تنیس","دوومیدانی"]',
        '["پارکینگ وسیع","مربی اختصاصی","کافه فضای باز","رختکن"]',
        '["۰۷:۰۰ - ۰۸:۳۰","۰۹:۰۰ - ۱۰:۳۰","۱۷:۰۰ - ۱۸:۳۰","۱۹:۰۰ - ۲۰:۳۰"]',
        '/images/venue-stadium.svg',
        1,
        '۰۶:۳۰ تا ۲۳:۰۰',
        'شش زمین پدل و چهار کورت تنیس خاکی در فضای سبز و آرام.'
    ),
    (
        5,
        'استودیو حرکت و تندرستی الهیه',
        'تهران، الهیه',
        'الهیه',
        'خیابان فرشته، پلاک ۲۲، طبقه همکف',
        6.3,
        '۶.۳ کیلومتر',
        4.8,
        74,
        380000,
        'شروع از ۳۸۰٬۰۰۰ تومان / ساعت',
        '["یوگا و تندرستی","پیلاتس"]',
        '["مت و تجهیزات کامل","نوشیدنی سلامت","فضای ریکاوری"]',
        '["۰۷:۳۰ - ۰۸:۳۰","۰۹:۰۰ - ۱۰:۰۰","۱۷:۰۰ - ۱۸:۰۰","۱۸:۳۰ - ۱۹:۳۰"]',
        '/images/venue-center.jpg',
        0,
        '۰۷:۰۰ تا ۲۱:۰۰',
        'فضای آرام با نور طبیعی برای کلاس‌های گروهی پیلاتس و یوگا.'
    ),
    (
        6,
        'مجموعه ورزشی ارم نیاوران',
        'تهران، نیاوران',
        'نیاوران',
        'خیابان باهنر، کوچه یاس، پلاک ۵',
        8.2,
        '۸.۲ کیلومتر',
        4.4,
        63,
        640000,
        'شروع از ۶۴۰٬۰۰۰ تومان / ساعت',
        '["فوتسال","بدمینتون","والیبال"]',
        '["پارکینگ","کمد اختصاصی","آب‌سردکن"]',
        '["۱۰:۰۰ - ۱۱:۳۰","۱۶:۰۰ - ۱۷:۳۰","۱۸:۰۰ - ۱۹:۳۰","۲۰:۰۰ - ۲۱:۳۰"]',
        '/images/venue-indoor.svg',
        0,
        '۰۸:۰۰ تا ۲۲:۳۰',
        'سالن سرپوشیده مناسب رقابت‌های دوستانه فوتسال و بدمینتون.'
    ),
    (
        7,
        'پدل کلاب فرمانیه',
        'تهران، فرمانیه',
        'فرمانیه',
        'بلوار اندرزگو، خیابان لواسانی، پلاک ۴۱',
        7.5,
        '۷.۵ کیلومتر',
        4.7,
        92,
        900000,
        'شروع از ۹۰۰٬۰۰۰ تومان / ساعت',
        '["پدل"]',
        '["زمین پانوراما","کافه","اجاره کفش و راکت","دوش"]',
        '["۰۸:۳۰ - ۱۰:۰۰","۱۵:۰۰ - ۱۶:۳۰","۱۷:۰۰ - ۱۸:۳۰","۱۹:۳۰ - ۲۱:۰۰"]',
        '/images/venue-stadium.svg',
        0,
        '۰۸:۰۰ تا ۲۳:۳۰',
        'دو زمین پانورامای مسقف با امکان برگزاری تورنمنت‌های آخر هفته.'
    ),
    (
        8,
        'خانه ورزش مهرشهر کرج',
        'کرج، مهرشهر',
        'مهرشهر',
        'بلوار شهرداری، فاز ۲، خیابان ۱۱۵',
        28.5,
        '۲۸.۵ کیلومتر',
        4.5,
        51,
        520000,
        'شروع از ۵۲۰٬۰۰۰ تومان / ساعت',
        '["پدل","فوتسال","بسکتبال"]',
        '["پارکینگ رایگان","رختکن","کافه"]',
        '["۰۹:۰۰ - ۱۰:۳۰","۱۶:۰۰ - ۱۷:۳۰","۱۸:۰۰ - ۱۹:۳۰","۲۰:۰۰ - ۲۱:۳۰"]',
        '/images/venue-center.jpg',
        0,
        '۰۸:۰۰ تا ۲۲:۳۰',
        'مجموعه چندورزشی غرب استان با زمین پدل روباز و سالن سرپوشیده.'
    )
ON CONFLICT(id) DO NOTHING;

INSERT INTO bookings (id, user_id, venue_id, slot_label, booking_date, price_toman, status, notes)
VALUES (
    1,
    1,
    1,
    '۱۸:۰۰ - ۱۹:۳۰',
    '۱۴۰۵/۰۹/۱۲',
    850000,
    'confirmed',
    'رزرو زمین شماره ۲ با دو عدد راکت امانتی'
)
ON CONFLICT(id) DO NOTHING;

INSERT INTO clubs (id, name, sport, city, description, members_count, schedule_label, level_label, image_url, is_joined)
VALUES
    (
        1,
        'باشگاه پدل غرب تهران',
        'پدل',
        'تهران، سعادت‌آباد',
        'دورهمی هفتگی بازیکنان پدل در محدوده سعادت‌آباد و شهرک غرب برای بازی‌های دونفره.',
        48,
        'دوشنبه‌ها و پنج‌شنبه‌ها • ۱۹:۰۰',
        'متوسط تا پیشرفته',
        '/images/activity-padel.svg',
        1
    ),
    (
        2,
        'گروه دویدن صبحگاهی پارک ملت',
        'دویدن',
        'تهران، ولیعصر',
        'دوهای سبک ۵ و ۸ کیلومتری پیش از ساعت کاری با گرم‌کردن گروهی.',
        94,
        'سه‌شنبه‌ها و جمعه‌ها • ۰۶:۴۵',
        'همه سطوح',
        '/images/activity-wellness.jpg',
        0
    ),
    (
        3,
        'تیم فوتسال پنج‌شنبه‌شب‌ها',
        'فوتسال',
        'تهران، نیاوران',
        'بازی منظم هفتگی در سالن سرپوشیده با ترکیب متعادل تیم‌ها.',
        32,
        'پنج‌شنبه‌ها • ۲۰:۰۰',
        'سطح متوسط',
        '/images/venue-indoor.svg',
        1
    ),
    (
        4,
        'حلقه یوگا و ریکاوری الهیه',
        'یوگا و تندرستی',
        'تهران، الهیه',
        'جلسات هفتگی تنفس، موبیلیتی و کشش تخصصی برای ورزشکاران راکتی.',
        61,
        'شنبه‌ها و سه‌شنبه‌ها • ۰۸:۰۰',
        'همه سطوح',
        '/images/venue-center.jpg',
        0
    ),
    (
        5,
        'کلوپ تنیس و اسکواش ونک',
        'تنیس',
        'تهران، ونک',
        'جدول چرخشی مسابقات انفرادی و دونفره در زمین‌های مرکز تهران.',
        39,
        'چهارشنبه‌ها • ۱۸:۳۰',
        'مقدماتی تا متوسط',
        '/images/venue-stadium.svg',
        0
    )
ON CONFLICT(id) DO NOTHING;

INSERT INTO club_members (club_id, user_id)
VALUES
    (1, 1),
    (3, 1)
ON CONFLICT(club_id, user_id) DO NOTHING;

INSERT INTO standings (id, rank, user_id, player_name, city, sport, matches_played, wins, points, win_rate, avatar_url)
VALUES
    (1, 1, NULL, 'کسری رفیعی', 'تهران، ونک', 'پدل', 24, 20, 1420, 83, ''),
    (2, 2, 1, 'آرمان کاظمی', 'تهران، سعادت‌آباد', 'پدل', 18, 15, 1280, 83, '/images/avatar-user.jpg'),
    (3, 3, NULL, 'سارا شریفی', 'تهران، شهرک غرب', 'پدل', 21, 16, 1210, 76, ''),
    (4, 4, NULL, 'پویا زندی', 'تهران، فرمانیه', 'پدل', 19, 14, 1150, 74, ''),
    (5, 5, NULL, 'نیما فرهادی', 'تهران، نیاوران', 'فوتسال', 22, 15, 1090, 68, ''),
    (6, 6, NULL, 'مهسا توکلی', 'تهران، الهیه', 'تنیس', 16, 11, 980, 69, ''),
    (7, 7, NULL, 'فرهاد کاشانی', 'تهران، سئول', 'پدل', 15, 9, 860, 60, ''),
    (8, 8, NULL, 'رها امیدی', 'کرج، مهرشهر', 'اسکواش', 14, 8, 790, 57, '')
ON CONFLICT(id) DO NOTHING;

INSERT INTO notifications (id, user_id, title, message, type, time_label, is_read)
VALUES
    (1, 1, 'یادآوری بازی پدل امشب', 'مسابقه «بازی دوستانه پدل دونفره» ساعت ۱۹:۰۰ در مجموعه سعادت‌آباد برگزار می‌شود.', 'reminder', '۱۰ دقیقه پیش', 0),
    (2, 1, 'تکمیل ظرفیت زمین', 'نفر سوم به بازی «بازی دوستانه پدل دونفره» پیوست. تنها ۱ جای خالی باقی مانده است.', 'activity', '۳۵ دقیقه پیش', 0),
    (3, 1, 'نشان جدید باز شد', 'نشان «بدون غیبت» به‌خاطر ۱۵ حضور به‌موقع به پروفایل شما اضافه شد.', 'badge', '۲ ساعت پیش', 0),
    (4, 1, 'ارتقای رتبه در جدول', 'با برد هفته گذشته، به رتبه دوم جدول پدل تهران صعود کردید.', 'standing', '۴ ساعت پیش', 0),
    (5, 1, 'رویداد جدید نزدیک شما', 'تمرین صبحگاهی موبیلیتی و یوگا برای سه‌شنبه در شهرک غرب ثبت شد.', 'activity', '۶ ساعت پیش', 0),
    (6, 1, 'دعوت به باشگاه پدل', 'دورهمی پنج‌شنبه‌شب باشگاه پدل غرب تهران از ساعت ۱۹:۰۰ باز شد.', 'club', 'دیروز', 0),
    (7, 1, 'تایید نوبت رزرو', 'سانس ۱۸:۰۰ تا ۱۹:۳۰ در مجموعه پدل و تنیس سعادت‌آباد آماده پذیرش است.', 'booking', 'دیروز', 0),
    (8, 1, 'پیشنهاد هم‌سطح', 'کسری رفیعی یک بازی سه‌ست پدل در مجموعه انقلاب ایجاد کرده است.', 'activity', '۲ روز پیش', 0),
    (9, 1, 'گزارش هفتگی فعالیت', 'این هفته ۴ ساعت و نیم در زمین بودید و رکورد ۱۸ بازی فصل را ثبت کردید.', 'stats', '۳ روز پیش', 0),
    (10, 1, 'تخفیف ساعت صبحگاهی', 'سانس‌های ۷ تا ۱۰ صبح استادیوم پدل انقلاب با نرخ ویژه فعال شدند.', 'venue', '۴ روز پیش', 0),
    (11, 1, 'مینی‌تورنمنت آخر هفته', 'ثبت‌نام مینی‌تورنمنت آمریکانو در پدل کلاب فرمانیه آغاز شده است.', 'activity', '۵ روز پیش', 0),
    (12, 1, 'خوش‌آمدگویی به هیلمو', 'پروفایل ورزشی شما در شهر تهران، سعادت‌آباد آماده هماهنگی بازی‌هاست.', 'system', '۱ هفته پیش', 0)
ON CONFLICT(id) DO NOTHING;

INSERT INTO user_health_profiles (
    user_id, age, gender, height_cm, weight_kg, target_weight_kg,
    resting_hr, max_hr, vo2max_est, injuries_json,
    weekly_distance_goal_km, weekly_active_minutes_goal, daily_steps_goal, daily_water_goal_ml
)
VALUES (1, 28, 'مرد', 178, 74.5, 72.0, 62, 188, 46.5, '[]', 25.0, 240, 10000, 2500)
ON CONFLICT(user_id) DO NOTHING;

INSERT INTO daily_health_logs (
    user_id, log_date, date_label, weight_kg, sleep_hours, sleep_quality,
    water_ml, steps_count, mood_level, soreness_level, stress_level,
    resting_hr, readiness_score, notes
)
VALUES
    (1, date('now', '-13 days'), '۱۳ روز پیش', 75.2, 6.8, 3, 2100, 7400, 3, 3, 3, 64, 67, 'شروع هفته تمرینی با ریکاوری سبک'),
    (1, date('now', '-12 days'), '۱۲ روز پیش', 75.1, 7.4, 4, 2400, 9600, 4, 2, 2, 63, 81, 'خواب منظم و آب‌رسانی مناسب'),
    (1, date('now', '-11 days'), '۱۱ روز پیش', 75.0, 7.8, 4, 2600, 11200, 4, 2, 2, 62, 84, 'انرژی خوب برای تمرین هوازی'),
    (1, date('now', '-10 days'), '۱۰ روز پیش', 74.9, 7.0, 3, 2200, 8100, 4, 3, 3, 63, 71, 'کمی خستگی بعد از صعود کوهستانی'),
    (1, date('now', '-9 days'), '۹ روز پیش', 74.9, 8.1, 5, 2700, 10400, 5, 1, 2, 61, 95, 'خواب عمیق و آمادگی کامل'),
    (1, date('now', '-8 days'), '۸ روز پیش', 74.8, 7.6, 4, 2500, 9900, 4, 2, 2, 62, 83, 'تمرین پدل و کشش عصرگاهی'),
    (1, date('now', '-7 days'), '۷ روز پیش', 74.8, 7.2, 4, 2300, 8800, 4, 2, 2, 62, 80, 'روز متعادل و تمرکز کاری'),
    (1, date('now', '-6 days'), '۶ روز پیش', 74.7, 7.9, 4, 2650, 12100, 5, 2, 1, 61, 90, 'دویدن صبحگاهی در پارک ملت'),
    (1, date('now', '-5 days'), '۵ روز پیش', 74.7, 7.5, 4, 2500, 10800, 4, 2, 2, 62, 83, 'رکاب‌زنی دور دریاچه چیتگر'),
    (1, date('now', '-4 days'), '۴ روز پیش', 74.6, 8.2, 5, 2800, 9200, 5, 1, 1, 60, 97, 'جلسه یوگا و موبیلیتی عالی'),
    (1, date('now', '-3 days'), '۳ روز پیش', 74.6, 7.1, 3, 2400, 13400, 4, 3, 2, 63, 76, 'کوهپیمایی ولنجک تا توچال'),
    (1, date('now', '-2 days'), '۲ روز پیش', 74.6, 7.7, 4, 2550, 9800, 4, 2, 2, 61, 84, 'تمرین انفجاری تاباتا در استودیو'),
    (1, date('now', '-1 days'), 'دیروز', 74.5, 8.0, 5, 2700, 11600, 5, 2, 1, 61, 94, 'تمپو پارک ملت و ریکاوری سریع'),
    (1, date('now'), 'امروز', 74.5, 7.8, 4, 2500, 10200, 4, 2, 2, 61, 84, 'آماده برای تمرین هدفمند امروز')
ON CONFLICT(user_id, log_date) DO NOTHING;

INSERT INTO workout_logs (
    id, user_id, workout_type, title, sport, date_label, recorded_at,
    duration_sec, distance_km, elevation_gain_m, calories_kcal,
    avg_pace_sec_per_km, avg_hr, max_hr, cadence, rpe,
    feeling_label, gear_name, segment_name,
    tabata_config_json, hr_zones_json, splits_json, route_points_json,
    kudos_count, kudos_given, notes
)
VALUES
    (
        1, 1, 'gps_endurance',
        'تمپو صبحگاهی پارک ملت و بلوار ولیعصر',
        'دویدن',
        'دیروز',
        datetime('now', '-1 days'),
        1860, 6.4, 68, 495,
        290, 156, 175, 174, 7,
        'پرقدرت', 'نایکی پگاسوس ۴۱', 'مسیر چنارهای پارک ملت تا جام‌جم',
        '{}',
        '[{"zone":"Z1","label":"ریکاوری","min_bpm":125,"max_bpm":138,"minutes":4,"percent":12,"color_hex":"#38BDF8"},{"zone":"Z2","label":"چربی‌سوزی هوازی","min_bpm":139,"max_bpm":150,"minutes":9,"percent":28,"color_hex":"#22C55E"},{"zone":"Z3","label":"استقامت هوازی","min_bpm":151,"max_bpm":163,"minutes":11,"percent":36,"color_hex":"#EAB308"},{"zone":"Z4","label":"آستانه بی‌هوازی","min_bpm":164,"max_bpm":175,"minutes":5,"percent":18,"color_hex":"#F97316"},{"zone":"Z5","label":"حداکثر توان","min_bpm":176,"max_bpm":188,"minutes":2,"percent":6,"color_hex":"#EF4444"}]',
        '[{"split_index":1,"label":"کیلومتر ۱","distance_km":1,"duration_sec":290,"pace_sec_per_km":290,"avg_hr":156,"elev_diff_m":9},{"split_index":2,"label":"کیلومتر ۲","distance_km":1,"duration_sec":294,"pace_sec_per_km":294,"avg_hr":159,"elev_diff_m":9},{"split_index":3,"label":"کیلومتر ۳","distance_km":1,"duration_sec":286,"pace_sec_per_km":286,"avg_hr":162,"elev_diff_m":9},{"split_index":4,"label":"کیلومتر ۴","distance_km":1,"duration_sec":290,"pace_sec_per_km":290,"avg_hr":153,"elev_diff_m":9},{"split_index":5,"label":"کیلومتر ۵","distance_km":1,"duration_sec":294,"pace_sec_per_km":294,"avg_hr":156,"elev_diff_m":9},{"split_index":6,"label":"کیلومتر ۶","distance_km":1,"duration_sec":286,"pace_sec_per_km":286,"avg_hr":159,"elev_diff_m":9},{"split_index":7,"label":"کیلومتر ۷","distance_km":0.4,"duration_sec":120,"pace_sec_per_km":300,"avg_hr":162,"elev_diff_m":14}]',
        '[{"lat":35.78175,"lng":51.413588,"elev":1414.0,"hr":158,"pace_sec":292,"dist_km":0.0},{"lat":35.782689,"lng":51.413531,"elev":1418.3,"hr":159,"pace_sec":294,"dist_km":0.22},{"lat":35.783585,"lng":51.413363,"elev":1422.0,"hr":159,"pace_sec":294,"dist_km":0.44},{"lat":35.784395,"lng":51.413091,"elev":1425.0,"hr":159,"pace_sec":295,"dist_km":0.66},{"lat":35.785081,"lng":51.412728,"elev":1426.9,"hr":158,"pace_sec":295,"dist_km":0.88},{"lat":35.785611,"lng":51.412292,"elev":1427.9,"hr":158,"pace_sec":295,"dist_km":1.1},{"lat":35.785961,"lng":51.411802,"elev":1427.8,"hr":158,"pace_sec":294,"dist_km":1.32},{"lat":35.786114,"lng":51.411282,"elev":1426.6,"hr":158,"pace_sec":292,"dist_km":1.54},{"lat":35.786062,"lng":51.410756,"elev":1424.5,"hr":159,"pace_sec":291,"dist_km":1.77},{"lat":35.78581,"lng":51.410248,"elev":1421.4,"hr":161,"pace_sec":289,"dist_km":1.99},{"lat":35.785367,"lng":51.409782,"elev":1417.5,"hr":163,"pace_sec":287,"dist_km":2.21},{"lat":35.784755,"lng":51.40938,"elev":1413.1,"hr":165,"pace_sec":285,"dist_km":2.43},{"lat":35.784003,"lng":51.409061,"elev":1408.2,"hr":167,"pace_sec":282,"dist_km":2.65},{"lat":35.783145,"lng":51.40884,"elev":1403.3,"hr":169,"pace_sec":280,"dist_km":2.87},{"lat":35.782222,"lng":51.408726,"elev":1398.4,"hr":170,"pace_sec":279,"dist_km":3.09},{"lat":35.781278,"lng":51.408726,"elev":1393.8,"hr":170,"pace_sec":277,"dist_km":3.31},{"lat":35.780355,"lng":51.40884,"elev":1389.7,"hr":169,"pace_sec":276,"dist_km":3.53},{"lat":35.779497,"lng":51.409061,"elev":1386.4,"hr":167,"pace_sec":275,"dist_km":3.75},{"lat":35.778745,"lng":51.40938,"elev":1383.9,"hr":165,"pace_sec":275,"dist_km":3.97},{"lat":35.778133,"lng":51.409782,"elev":1382.4,"hr":163,"pace_sec":275,"dist_km":4.19},{"lat":35.77769,"lng":51.410248,"elev":1382.0,"hr":161,"pace_sec":276,"dist_km":4.41},{"lat":35.777438,"lng":51.410756,"elev":1382.6,"hr":159,"pace_sec":277,"dist_km":4.63},{"lat":35.777386,"lng":51.411282,"elev":1384.3,"hr":158,"pace_sec":278,"dist_km":4.86},{"lat":35.777539,"lng":51.411802,"elev":1387.0,"hr":158,"pace_sec":280,"dist_km":5.08},{"lat":35.777889,"lng":51.412292,"elev":1390.5,"hr":158,"pace_sec":282,"dist_km":5.3},{"lat":35.778419,"lng":51.412728,"elev":1394.7,"hr":158,"pace_sec":284,"dist_km":5.52},{"lat":35.779105,"lng":51.413091,"elev":1399.3,"hr":159,"pace_sec":286,"dist_km":5.74},{"lat":35.779915,"lng":51.413363,"elev":1404.2,"hr":159,"pace_sec":289,"dist_km":5.96},{"lat":35.780811,"lng":51.413531,"elev":1409.2,"hr":159,"pace_sec":291,"dist_km":6.18},{"lat":35.78175,"lng":51.413588,"elev":1414.0,"hr":158,"pace_sec":292,"dist_km":6.4}]',
        14, 0, 'هوای خنک صبحگاهی و حفظ کادنس ثابت در شیب ملایم ولیعصر.'
    ),
    (
        2, 1, 'tabata_hiit',
        'تمرین تاباتا چربی‌سوزی و توان انفجاری',
        'HIIT و تاباتا',
        '۲ روز پیش',
        datetime('now', '-2 days'),
        1080, 0, 0, 235,
        0, 162, 182, 0, 8,
        'انفجاری', 'مت تمرینی هیلمو', 'استودیو تاباتای هیلمو',
        '{"prepare_sec":10,"work_sec":20,"rest_sec":10,"rounds":8,"cycles":3,"cycle_rest_sec":60,"exercises":["برپی انفجاری","اسکات پرشی","کوهنوردی سریع","شفل جانبی"]}',
        '[{"zone":"Z1","label":"ریکاوری","min_bpm":125,"max_bpm":138,"minutes":2,"percent":10,"color_hex":"#38BDF8"},{"zone":"Z2","label":"چربی‌سوزی هوازی","min_bpm":139,"max_bpm":150,"minutes":3,"percent":15,"color_hex":"#22C55E"},{"zone":"Z3","label":"استقامت هوازی","min_bpm":151,"max_bpm":163,"minutes":4,"percent":25,"color_hex":"#EAB308"},{"zone":"Z4","label":"آستانه بی‌هوازی","min_bpm":164,"max_bpm":175,"minutes":6,"percent":32,"color_hex":"#F97316"},{"zone":"Z5","label":"حداکثر توان","min_bpm":176,"max_bpm":188,"minutes":3,"percent":18,"color_hex":"#EF4444"}]',
        '[{"split_index":1,"label":"چرخه ۱","distance_km":0,"duration_sec":360,"pace_sec_per_km":0,"avg_hr":158,"elev_diff_m":0},{"split_index":2,"label":"چرخه ۲","distance_km":0,"duration_sec":360,"pace_sec_per_km":0,"avg_hr":164,"elev_diff_m":0},{"split_index":3,"label":"چرخه ۳","distance_km":0,"duration_sec":360,"pace_sec_per_km":0,"avg_hr":170,"elev_diff_m":0}]',
        '[]',
        9, 0, '۳ چرخه کامل ۲۰ ثانیه فشار حداکثری و ۱۰ ثانیه استراحت با ضربان بالا.'
    ),
    (
        3, 1, 'gps_endurance',
        'صعود کوهستانی ولنجک تا ایستگاه توچال',
        'کوهنوردی و تریل',
        '۳ روز پیش',
        datetime('now', '-3 days'),
        2940, 4.8, 225, 580,
        612, 158, 179, 148, 8,
        'چالشی', 'سالومون اسپیدکراس ۶', 'مسیر بام تهران به ایستگاه یک توچال',
        '{}',
        '[{"zone":"Z1","label":"ریکاوری","min_bpm":125,"max_bpm":138,"minutes":5,"percent":10,"color_hex":"#38BDF8"},{"zone":"Z2","label":"چربی‌سوزی هوازی","min_bpm":139,"max_bpm":150,"minutes":7,"percent":15,"color_hex":"#22C55E"},{"zone":"Z3","label":"استقامت هوازی","min_bpm":151,"max_bpm":163,"minutes":12,"percent":25,"color_hex":"#EAB308"},{"zone":"Z4","label":"آستانه بی‌هوازی","min_bpm":164,"max_bpm":175,"minutes":16,"percent":32,"color_hex":"#F97316"},{"zone":"Z5","label":"حداکثر توان","min_bpm":176,"max_bpm":188,"minutes":9,"percent":18,"color_hex":"#EF4444"}]',
        '[{"split_index":1,"label":"کیلومتر ۱","distance_km":1,"duration_sec":612,"pace_sec_per_km":612,"avg_hr":158,"elev_diff_m":45},{"split_index":2,"label":"کیلومتر ۲","distance_km":1,"duration_sec":616,"pace_sec_per_km":616,"avg_hr":161,"elev_diff_m":45},{"split_index":3,"label":"کیلومتر ۳","distance_km":1,"duration_sec":608,"pace_sec_per_km":608,"avg_hr":164,"elev_diff_m":45},{"split_index":4,"label":"کیلومتر ۴","distance_km":1,"duration_sec":612,"pace_sec_per_km":612,"avg_hr":155,"elev_diff_m":45},{"split_index":5,"label":"کیلومتر ۵","distance_km":0.8,"duration_sec":492,"pace_sec_per_km":615,"avg_hr":158,"elev_diff_m":45}]',
        '[{"lat":35.8042,"lng":51.398325,"elev":1740.0,"hr":158,"pace_sec":548,"dist_km":0.0},{"lat":35.804703,"lng":51.398831,"elev":1747.8,"hr":159,"pace_sec":549,"dist_km":0.17},{"lat":35.805207,"lng":51.39927,"elev":1755.5,"hr":160,"pace_sec":551,"dist_km":0.33},{"lat":35.80571,"lng":51.399584,"elev":1763.3,"hr":161,"pace_sec":553,"dist_km":0.5},{"lat":35.806214,"lng":51.399743,"elev":1771.0,"hr":162,"pace_sec":556,"dist_km":0.66},{"lat":35.806717,"lng":51.399742,"elev":1778.8,"hr":163,"pace_sec":558,"dist_km":0.83},{"lat":35.807221,"lng":51.399607,"elev":1786.6,"hr":164,"pace_sec":561,"dist_km":0.99},{"lat":35.807724,"lng":51.399389,"elev":1794.3,"hr":165,"pace_sec":564,"dist_km":1.16},{"lat":35.808228,"lng":51.399153,"elev":1802.1,"hr":165,"pace_sec":567,"dist_km":1.32},{"lat":35.808731,"lng":51.398969,"elev":1809.8,"hr":166,"pace_sec":571,"dist_km":1.49},{"lat":35.809234,"lng":51.398896,"elev":1817.6,"hr":166,"pace_sec":574,"dist_km":1.66},{"lat":35.809738,"lng":51.398973,"elev":1825.3,"hr":166,"pace_sec":577,"dist_km":1.82},{"lat":35.810241,"lng":51.399212,"elev":1833.1,"hr":166,"pace_sec":580,"dist_km":1.99},{"lat":35.810745,"lng":51.399595,"elev":1840.9,"hr":166,"pace_sec":583,"dist_km":2.15},{"lat":35.811248,"lng":51.400075,"elev":1848.6,"hr":166,"pace_sec":586,"dist_km":2.32},{"lat":35.811752,"lng":51.40059,"elev":1856.4,"hr":166,"pace_sec":588,"dist_km":2.48},{"lat":35.812255,"lng":51.40107,"elev":1864.1,"hr":166,"pace_sec":590,"dist_km":2.65},{"lat":35.812759,"lng":51.401453,"elev":1871.9,"hr":166,"pace_sec":592,"dist_km":2.81},{"lat":35.813262,"lng":51.401692,"elev":1879.7,"hr":166,"pace_sec":594,"dist_km":2.98},{"lat":35.813766,"lng":51.401769,"elev":1887.4,"hr":166,"pace_sec":595,"dist_km":3.14},{"lat":35.814269,"lng":51.401696,"elev":1895.2,"hr":167,"pace_sec":596,"dist_km":3.31},{"lat":35.814772,"lng":51.401512,"elev":1902.9,"hr":167,"pace_sec":596,"dist_km":3.48},{"lat":35.815276,"lng":51.401276,"elev":1910.7,"hr":167,"pace_sec":596,"dist_km":3.64},{"lat":35.815779,"lng":51.401058,"elev":1918.4,"hr":168,"pace_sec":596,"dist_km":3.81},{"lat":35.816283,"lng":51.400923,"elev":1926.2,"hr":168,"pace_sec":595,"dist_km":3.97},{"lat":35.816786,"lng":51.400922,"elev":1934.0,"hr":169,"pace_sec":595,"dist_km":4.14},{"lat":35.81729,"lng":51.401081,"elev":1941.7,"hr":170,"pace_sec":594,"dist_km":4.3},{"lat":35.817793,"lng":51.401395,"elev":1949.5,"hr":171,"pace_sec":593,"dist_km":4.47},{"lat":35.818297,"lng":51.401834,"elev":1957.2,"hr":172,"pace_sec":592,"dist_km":4.63},{"lat":35.8188,"lng":51.40234,"elev":1965.0,"hr":173,"pace_sec":592,"dist_km":4.8}]',
        21, 0, 'شیب پیوسته از ارتفاع ۱۷۴۰ به ۱۹۶۵ متر با تمرکز روی تنفس ریتمیک.'
    ),
    (
        4, 1, 'recovery',
        'جلسه ریکاوری، موبیلیتی و یوگا',
        'یوگا و تندرستی',
        '۴ روز پیش',
        datetime('now', '-4 days'),
        2400, 0, 0, 165,
        0, 102, 122, 0, 3,
        'آرام و سبک', 'مت چوب‌پنبه ۴ میلی‌متری', 'استودیو آرامش الهیه',
        '{}',
        '[{"zone":"Z1","label":"ریکاوری","min_bpm":125,"max_bpm":138,"minutes":18,"percent":45,"color_hex":"#38BDF8"},{"zone":"Z2","label":"چربی‌سوزی هوازی","min_bpm":139,"max_bpm":150,"minutes":15,"percent":38,"color_hex":"#22C55E"},{"zone":"Z3","label":"استقامت هوازی","min_bpm":151,"max_bpm":163,"minutes":5,"percent":13,"color_hex":"#EAB308"},{"zone":"Z4","label":"آستانه بی‌هوازی","min_bpm":164,"max_bpm":175,"minutes":2,"percent":4,"color_hex":"#F97316"},{"zone":"Z5","label":"حداکثر توان","min_bpm":176,"max_bpm":188,"minutes":0,"percent":0,"color_hex":"#EF4444"}]',
        '[{"split_index":1,"label":"گرم‌کردن","distance_km":0,"duration_sec":480,"pace_sec_per_km":0,"avg_hr":87,"elev_diff_m":0},{"split_index":2,"label":"بدنه اصلی تمرین","distance_km":0,"duration_sec":1080,"pace_sec_per_km":0,"avg_hr":107,"elev_diff_m":0},{"split_index":3,"label":"اوج تمرکز و فشار","distance_km":0,"duration_sec":480,"pace_sec_per_km":0,"avg_hr":114,"elev_diff_m":0},{"split_index":4,"label":"سردکردن و کشش","distance_km":0,"duration_sec":360,"pace_sec_per_km":0,"avg_hr":84,"elev_diff_m":0}]',
        '[]',
        7, 0, 'کشش همسترینگ، بازکردن لگن و تنفس جعبه‌ای برای بازسازی عضلانی.'
    ),
    (
        5, 1, 'gps_endurance',
        'رکاب‌زنی استقامتی دور دریاچه چیتگر',
        'دوچرخه‌سواری',
        '۵ روز پیش',
        datetime('now', '-5 days'),
        2460, 16.2, 52, 520,
        152, 142, 166, 86, 6,
        'روان', 'جاینت اسکپ دیسک', 'پیست ساحلی دریاچه شهدای خلیج فارس',
        '{}',
        '[{"zone":"Z1","label":"ریکاوری","min_bpm":125,"max_bpm":138,"minutes":5,"percent":12,"color_hex":"#38BDF8"},{"zone":"Z2","label":"چربی‌سوزی هوازی","min_bpm":139,"max_bpm":150,"minutes":11,"percent":28,"color_hex":"#22C55E"},{"zone":"Z3","label":"استقامت هوازی","min_bpm":151,"max_bpm":163,"minutes":15,"percent":36,"color_hex":"#EAB308"},{"zone":"Z4","label":"آستانه بی‌هوازی","min_bpm":164,"max_bpm":175,"minutes":7,"percent":18,"color_hex":"#F97316"},{"zone":"Z5","label":"حداکثر توان","min_bpm":176,"max_bpm":188,"minutes":3,"percent":6,"color_hex":"#EF4444"}]',
        '[{"split_index":1,"label":"کیلومتر ۱","distance_km":1,"duration_sec":152,"pace_sec_per_km":152,"avg_hr":142,"elev_diff_m":3},{"split_index":2,"label":"کیلومتر ۲","distance_km":1,"duration_sec":156,"pace_sec_per_km":156,"avg_hr":145,"elev_diff_m":3},{"split_index":3,"label":"کیلومتر ۳","distance_km":1,"duration_sec":148,"pace_sec_per_km":148,"avg_hr":148,"elev_diff_m":3},{"split_index":4,"label":"کیلومتر ۴","distance_km":1,"duration_sec":152,"pace_sec_per_km":152,"avg_hr":139,"elev_diff_m":3},{"split_index":5,"label":"کیلومتر ۵","distance_km":1,"duration_sec":156,"pace_sec_per_km":156,"avg_hr":142,"elev_diff_m":3},{"split_index":6,"label":"کیلومتر ۶","distance_km":1,"duration_sec":148,"pace_sec_per_km":148,"avg_hr":145,"elev_diff_m":3},{"split_index":7,"label":"کیلومتر ۷","distance_km":1,"duration_sec":152,"pace_sec_per_km":152,"avg_hr":148,"elev_diff_m":3},{"split_index":8,"label":"کیلومتر ۸","distance_km":1,"duration_sec":156,"pace_sec_per_km":156,"avg_hr":139,"elev_diff_m":3},{"split_index":9,"label":"کیلومتر ۹","distance_km":1,"duration_sec":148,"pace_sec_per_km":148,"avg_hr":142,"elev_diff_m":3},{"split_index":10,"label":"کیلومتر ۱۰","distance_km":1,"duration_sec":152,"pace_sec_per_km":152,"avg_hr":145,"elev_diff_m":3},{"split_index":11,"label":"کیلومتر ۱۱","distance_km":1,"duration_sec":156,"pace_sec_per_km":156,"avg_hr":148,"elev_diff_m":3},{"split_index":12,"label":"کیلومتر ۱۲","distance_km":1,"duration_sec":148,"pace_sec_per_km":148,"avg_hr":139,"elev_diff_m":3},{"split_index":13,"label":"کیلومتر ۱۳","distance_km":1,"duration_sec":152,"pace_sec_per_km":152,"avg_hr":142,"elev_diff_m":3},{"split_index":14,"label":"کیلومتر ۱۴","distance_km":1,"duration_sec":156,"pace_sec_per_km":156,"avg_hr":145,"elev_diff_m":3},{"split_index":15,"label":"کیلومتر ۱۵","distance_km":1,"duration_sec":148,"pace_sec_per_km":148,"avg_hr":148,"elev_diff_m":3},{"split_index":16,"label":"کیلومتر ۱۶","distance_km":1,"duration_sec":152,"pace_sec_per_km":152,"avg_hr":139,"elev_diff_m":3},{"split_index":17,"label":"کیلومتر ۱۷","distance_km":0.2,"duration_sec":28,"pace_sec_per_km":140,"avg_hr":142,"elev_diff_m":4}]',
        '[{"lat":35.745,"lng":51.22282,"elev":1283.8,"hr":146,"pace_sec":152,"dist_km":0.0},{"lat":35.746204,"lng":51.22266,"elev":1286.2,"hr":147,"pace_sec":153,"dist_km":0.52},{"lat":35.747358,"lng":51.222186,"elev":1288.2,"hr":147,"pace_sec":154,"dist_km":1.05},{"lat":35.748416,"lng":51.221418,"elev":1289.9,"hr":147,"pace_sec":155,"dist_km":1.57},{"lat":35.749334,"lng":51.220388,"elev":1291.1,"hr":147,"pace_sec":155,"dist_km":2.09},{"lat":35.750075,"lng":51.219136,"elev":1291.8,"hr":146,"pace_sec":155,"dist_km":2.61},{"lat":35.750608,"lng":51.217716,"elev":1292.0,"hr":146,"pace_sec":154,"dist_km":3.14},{"lat":35.750911,"lng":51.216184,"elev":1291.6,"hr":146,"pace_sec":153,"dist_km":3.66},{"lat":35.750972,"lng":51.214604,"elev":1290.7,"hr":147,"pace_sec":152,"dist_km":4.18},{"lat":35.750789,"lng":51.21304,"elev":1289.2,"hr":148,"pace_sec":150,"dist_km":4.7},{"lat":35.750369,"lng":51.211556,"elev":1287.3,"hr":150,"pace_sec":148,"dist_km":5.23},{"lat":35.749729,"lng":51.210213,"elev":1285.1,"hr":152,"pace_sec":146,"dist_km":5.75},{"lat":35.748895,"lng":51.209067,"elev":1282.6,"hr":154,"pace_sec":144,"dist_km":6.27},{"lat":35.747902,"lng":51.208163,"elev":1279.9,"hr":156,"pace_sec":142,"dist_km":6.79},{"lat":35.74679,"lng":51.207539,"elev":1277.2,"hr":157,"pace_sec":140,"dist_km":7.32},{"lat":35.745605,"lng":51.20722,"elev":1274.5,"hr":158,"pace_sec":139,"dist_km":7.84},{"lat":35.744395,"lng":51.20722,"elev":1272.0,"hr":158,"pace_sec":137,"dist_km":8.36},{"lat":35.74321,"lng":51.207539,"elev":1269.8,"hr":157,"pace_sec":136,"dist_km":8.88},{"lat":35.742098,"lng":51.208163,"elev":1267.9,"hr":156,"pace_sec":135,"dist_km":9.41},{"lat":35.741105,"lng":51.209067,"elev":1266.4,"hr":154,"pace_sec":135,"dist_km":9.93},{"lat":35.740271,"lng":51.210213,"elev":1265.4,"hr":152,"pace_sec":135,"dist_km":10.45},{"lat":35.739631,"lng":51.211556,"elev":1265.0,"hr":150,"pace_sec":136,"dist_km":10.97},{"lat":35.739211,"lng":51.21304,"elev":1265.1,"hr":148,"pace_sec":136,"dist_km":11.5},{"lat":35.739028,"lng":51.214604,"elev":1265.8,"hr":147,"pace_sec":138,"dist_km":12.02},{"lat":35.739089,"lng":51.216184,"elev":1267.0,"hr":146,"pace_sec":139,"dist_km":12.54},{"lat":35.739392,"lng":51.217716,"elev":1268.7,"hr":146,"pace_sec":141,"dist_km":13.06},{"lat":35.739925,"lng":51.219136,"elev":1270.7,"hr":146,"pace_sec":143,"dist_km":13.59},{"lat":35.740666,"lng":51.220388,"elev":1273.1,"hr":147,"pace_sec":145,"dist_km":14.11},{"lat":35.741584,"lng":51.221418,"elev":1275.7,"hr":147,"pace_sec":147,"dist_km":14.63},{"lat":35.742642,"lng":51.222186,"elev":1278.4,"hr":147,"pace_sec":149,"dist_km":15.15},{"lat":35.743796,"lng":51.22266,"elev":1281.1,"hr":147,"pace_sec":151,"dist_km":15.68},{"lat":35.745,"lng":51.22282,"elev":1283.8,"hr":146,"pace_sec":152,"dist_km":16.2}]',
        18, 0, 'دو دور کامل پیست دوچرخه کنار دریاچه با باد ملایم غربی.'
    ),
    (
        6, 1, 'gps_endurance',
        'پدل و چابکی زمین سعادت‌آباد',
        'پدل',
        '۷ روز پیش',
        datetime('now', '-7 days'),
        3600, 2.6, 12, 540,
        360, 146, 172, 132, 7,
        'رقابتی', 'راکت بابولات وایپر', 'مجموعه پدل و تنیس سعادت‌آباد',
        '{}',
        '[{"zone":"Z1","label":"ریکاوری","min_bpm":125,"max_bpm":138,"minutes":7,"percent":12,"color_hex":"#38BDF8"},{"zone":"Z2","label":"چربی‌سوزی هوازی","min_bpm":139,"max_bpm":150,"minutes":17,"percent":28,"color_hex":"#22C55E"},{"zone":"Z3","label":"استقامت هوازی","min_bpm":151,"max_bpm":163,"minutes":21,"percent":36,"color_hex":"#EAB308"},{"zone":"Z4","label":"آستانه بی‌هوازی","min_bpm":164,"max_bpm":175,"minutes":11,"percent":18,"color_hex":"#F97316"},{"zone":"Z5","label":"حداکثر توان","min_bpm":176,"max_bpm":188,"minutes":4,"percent":6,"color_hex":"#EF4444"}]',
        '[{"split_index":1,"label":"کیلومتر ۱","distance_km":1,"duration_sec":360,"pace_sec_per_km":360,"avg_hr":146,"elev_diff_m":4},{"split_index":2,"label":"کیلومتر ۲","distance_km":1,"duration_sec":364,"pace_sec_per_km":364,"avg_hr":149,"elev_diff_m":4},{"split_index":3,"label":"کیلومتر ۳","distance_km":0.6,"duration_sec":2876,"pace_sec_per_km":4793,"avg_hr":143,"elev_diff_m":4}]',
        '[{"lat":35.78285,"lng":51.37736,"elev":1462.6,"hr":150,"pace_sec":367,"dist_km":0.0},{"lat":35.783159,"lng":51.377309,"elev":1463.8,"hr":151,"pace_sec":369,"dist_km":0.1},{"lat":35.783448,"lng":51.377161,"elev":1464.8,"hr":151,"pace_sec":370,"dist_km":0.21},{"lat":35.7837,"lng":51.376924,"elev":1465.5,"hr":151,"pace_sec":370,"dist_km":0.31},{"lat":35.783899,"lng":51.376613,"elev":1465.9,"hr":150,"pace_sec":370,"dist_km":0.42},{"lat":35.784031,"lng":51.376248,"elev":1466.0,"hr":150,"pace_sec":369,"dist_km":0.52},{"lat":35.78409,"lng":51.375851,"elev":1465.7,"hr":150,"pace_sec":367,"dist_km":0.62},{"lat":35.78407,"lng":51.375448,"elev":1465.1,"hr":152,"pace_sec":365,"dist_km":0.73},{"lat":35.783974,"lng":51.375064,"elev":1464.2,"hr":154,"pace_sec":363,"dist_km":0.83},{"lat":35.783807,"lng":51.374724,"elev":1463.0,"hr":156,"pace_sec":361,"dist_km":0.94},{"lat":35.78358,"lng":51.374447,"elev":1461.7,"hr":159,"pace_sec":358,"dist_km":1.04},{"lat":35.783307,"lng":51.374253,"elev":1460.4,"hr":161,"pace_sec":356,"dist_km":1.14},{"lat":35.783006,"lng":51.374153,"elev":1459.0,"hr":162,"pace_sec":354,"dist_km":1.25},{"lat":35.782694,"lng":51.374153,"elev":1457.7,"hr":162,"pace_sec":352,"dist_km":1.35},{"lat":35.782393,"lng":51.374253,"elev":1456.6,"hr":161,"pace_sec":351,"dist_km":1.46},{"lat":35.78212,"lng":51.374447,"elev":1455.8,"hr":159,"pace_sec":350,"dist_km":1.56},{"lat":35.781893,"lng":51.374724,"elev":1455.2,"hr":156,"pace_sec":350,"dist_km":1.66},{"lat":35.781726,"lng":51.375064,"elev":1455.0,"hr":154,"pace_sec":351,"dist_km":1.77},{"lat":35.78163,"lng":51.375448,"elev":1455.1,"hr":152,"pace_sec":352,"dist_km":1.87},{"lat":35.78161,"lng":51.375851,"elev":1455.6,"hr":150,"pace_sec":353,"dist_km":1.98},{"lat":35.781669,"lng":51.376248,"elev":1456.3,"hr":150,"pace_sec":356,"dist_km":2.08},{"lat":35.781801,"lng":51.376613,"elev":1457.4,"hr":150,"pace_sec":358,"dist_km":2.18},{"lat":35.782,"lng":51.376924,"elev":1458.6,"hr":151,"pace_sec":360,"dist_km":2.29},{"lat":35.782252,"lng":51.377161,"elev":1459.9,"hr":151,"pace_sec":363,"dist_km":2.39},{"lat":35.782541,"lng":51.377309,"elev":1461.3,"hr":151,"pace_sec":365,"dist_km":2.5},{"lat":35.78285,"lng":51.37736,"elev":1462.6,"hr":150,"pace_sec":367,"dist_km":2.6}]',
        12, 0, 'مسابقه دونفره سه ست همراه با تمرین واکنش سریع روی تور.'
    )
ON CONFLICT(id) DO NOTHING;

INSERT INTO tabata_presets (
    id, user_id, title, subtitle, sport_focus,
    prepare_sec, work_sec, rest_sec, rounds, cycles, cycle_rest_sec,
    exercises_json, estimated_kcal
)
VALUES
    (
        1, NULL,
        'تاباتای کلاسیک چربی‌سوزی',
        'پروتکل استاندارد ۲۰/۱۰ برای افزایش توان متابولیک',
        'HIIT',
        10, 20, 10, 8, 3, 60,
        '["برپی انفجاری","اسکات پرشی","کوهنوردی سریع","زانوبلند درجا"]',
        210
    ),
    (
        2, NULL,
        'چابکی و انفجار پدل',
        'تقویت واکنش جانبی، اسپلیت‌استپ و شتاب‌گیری در زمین پدل',
        'پدل',
        10, 25, 15, 6, 3, 45,
        '["شفل جانبی سریع","لانج جهشی","اسکیت پرشی","پله چابکی"]',
        225
    ),
    (
        3, NULL,
        'استقامت هوازی دویدن',
        'تکرارهای سرعتی برای بهبود VO2Max و کادنس دویدن',
        'دویدن',
        15, 30, 15, 8, 2, 60,
        '["اسپرینت تپه","گام بلند پرشی","زانوبلند سرعتی","پرش دوتایی"]',
        250
    ),
    (
        4, NULL,
        'ریست هسته بدن و موبیلیتی',
        'پایداری میان‌تنه و ریکاوری فعال بدون فشار مفصلی',
        'تندرستی و ریکاوری',
        10, 30, 15, 6, 2, 40,
        '["پلانک چرخشی","باگ مرده کنترل‌شده","پل باسن تک‌لا","بازشدن قفسه سینه"]',
        120
    )
ON CONFLICT(id) DO NOTHING;


-- Registered Doctors (id 101..104)
INSERT INTO users (
    id, email, full_name, city, bio, avatar_url, banner_url, role,
    onboarding_completed, preferred_sports_json, goal, preferred_time, level_label, weekly_frequency
)
VALUES
    (
        101,
        'dr.rezayi@healmo.ir',
        'دکتر مریم رضایی',
        'تهران، ونک',
        'متخصص طب ورزشی و پیشگیری از آسیب‌های استقامتی و دویدن با سابقه همکاری با دونده‌های ماراتن.',
        '/images/avatar-user.jpg',
        '/images/profile-skyline.svg',
        'doctor',
        1,
        '["دویدن","کوهنوردی و تریل","دوچرخه‌سواری"]',
        'بازگشت ایمن ورزشکاران استقامتی به تمرین',
        'صبحگاهی',
        'حرفه‌ای',
        5
    ),
    (
        102,
        'dr.moradi@healmo.ir',
        'دکتر امیرحسین مرادی',
        'تهران، سعادت‌آباد',
        'فوق‌تخصص ارتوپدی شانه و زانو، آسیب‌های رباطی و ورزش‌های راکتی از جمله پدل و تنیس.',
        '/images/avatar-user.jpg',
        '/images/profile-skyline.svg',
        'doctor',
        1,
        '["پدل","تنیس","اسکواش","بدمینتون"]',
        'درمان تخصصی مفاصل و بازتوانی ورزش‌های راکتی',
        'عصرگاهی',
        'حرفه‌ای',
        4
    ),
    (
        103,
        'dr.kiani@healmo.ir',
        'دکتر نیلوفر کیانی',
        'تهران و کرج، شهرک غرب',
        'دکترای تخصصی فیزیوتراپی و بازتوانی ورزشی، اصلاح الگوهای حرکتی، کمر و مچ پا در تهران و کرج.',
        '/images/avatar-user.jpg',
        '/images/profile-skyline.svg',
        'doctor',
        1,
        '["یوگا و تندرستی","پیلاتس","بازتوانی","بدنسازی"]',
        'اصلاح حرکتی و توان‌بخشی بدون درد',
        'صبحگاهی',
        'حرفه‌ای',
        5
    ),
    (
        104,
        'dr.sadeghi@healmo.ir',
        'دکتر فریدون صادقی',
        'تهران، الهیه',
        'متخصص قلب و فیزیولوژی ورزش، پایش ضربان قلب، VO2Max و ارزیابی ناهنجاری‌های قلبی در تمرینات پرفشار.',
        '/images/avatar-user.jpg',
        '/images/profile-skyline.svg',
        'doctor',
        1,
        '["HIIT و تاباتا","دویدن","دوچرخه‌سواری"]',
        'تنظیم ایمن زون‌های ضربان قلب و پیشگیری از فشار بیش‌ازحد',
        'عصرگاهی',
        'حرفه‌ای',
        4
    )
ON CONFLICT(id) DO NOTHING;

INSERT INTO user_stats (user_id, matches_played, hours_on_court, on_time_rate, no_show_rate)
VALUES
    (101, 0, 0, 100, 0),
    (102, 0, 0, 100, 0),
    (103, 0, 0, 100, 0),
    (104, 0, 0, 100, 0)
ON CONFLICT(user_id) DO NOTHING;

INSERT INTO doctor_profiles (
    user_id, medical_council_code, specialty, clinic_name, city, bio,
    supported_sports_json, years_experience, consultation_fee_toman, rating,
    is_verified, accepts_emergency, avatar_url
)
VALUES
    (
        101,
        'IRMC-۱۴۸۲۰',
        'متخصص طب ورزشی و آسیب‌های دویدن',
        'کلینیک طب ورزش آفتاب ونک',
        'تهران، ونک',
        'ارزیابی بیومکانیک دویدن، پیشگیری از التهاب تاندون آشیل و زانوی دونده با پروتکل بازگشت تدریجی.',
        '["دویدن","کوهنوردی و تریل","دوچرخه‌سواری","فوتسال"]',
        11,
        480000,
        4.9,
        1,
        1,
        '/images/avatar-user.jpg'
    ),
    (
        102,
        'IRMC-۱۷۳۹۵',
        'فوق‌تخصص ارتوپدی شانه و زانو و ورزش‌های راکتی',
        'مرکز ارتوپدی ورزشی پالس سعادت‌آباد',
        'تهران، سعادت‌آباد',
        'تشخیص و درمان کشیدگی روتاتور کاف، آرنج تنیس‌بازان، پیچ‌خوردگی مچ پا و آسیب‌های منیسک در پدل و تنیس.',
        '["پدل","تنیس","اسکواش","بدمینتون","فوتسال"]',
        14,
        620000,
        4.9,
        1,
        1,
        '/images/avatar-user.jpg'
    ),
    (
        103,
        'IRMC-۲۱۹۰۴',
        'دکترای تخصصی فیزیوتراپی و بازتوانی ورزشی',
        'کلینیک توان‌بخشی حرکت‌نو (تهران / کرج)',
        'تهران و کرج',
        'طراحی برنامه فیزیوتراپی مرحله‌به‌مرحله برای کمر، زانو و مچ پا همراه با تمرینات موبیلیتی و پایداری مفصل.',
        '["یوگا و تندرستی","پیلاتس","بدنسازی","دویدن","پدل"]',
        9,
        420000,
        4.8,
        1,
        1,
        '/images/avatar-user.jpg'
    ),
    (
        104,
        'IRMC-۱۰۶۵۱',
        'متخصص قلب و فیزیولوژی ورزش',
        'مرکز سنجش قلب و عملکرد ورزشی الهیه',
        'تهران، الهیه',
        'پایش نوسانات ضربان قلب، اکسیژن خون و تعیین سقف مجاز ضربان (Safe HR Cap) برای تمرینات HIIT و استقامتی.',
        '["HIIT و تاباتا","دویدن","دوچرخه‌سواری","پدل"]',
        16,
        590000,
        5.0,
        1,
        1,
        '/images/avatar-user.jpg'
    )
ON CONFLICT(user_id) DO NOTHING;

-- Curated Workout Gear Items (12 items covering all 6 training modes and injury tags)
INSERT INTO workout_gear_items (
    id, slug, name, brand, category, sport, training_modes_json, injury_tags_json,
    price_toman, original_price_toman, price_label, rating, stock_count, badge_label, why_needed, features_json, image_url
)
VALUES
    (
        1,
        'polar-h10-chest-strap',
        'سنسور سینه ضربان قلب پولار H10',
        'Polar',
        'سنسور و پایش',
        'دویدن و HIIT',
        '["endurance_gps","hiit_tabata","racket_court"]',
        '["پایش ضربان"]',
        4850000,
        5300000,
        '۴٬۸۵۰٬۰۰۰ تومان',
        4.9,
        18,
        'پرفروش کلینیکی',
        'ثبت دقیق ECG ضربان قلب بدون تاخیر در تمرینات انفجاری تاباتا و کنترل سقف مجاز ضربان پزشک.',
        '["دقت ECG با بلوتوث دوگانه","ضدآب تا ۳۰ متر","هشدار عبور از سقف ضربان مجاز"]',
        '/images/activity-wellness.jpg'
    ),
    (
        2,
        'bauerfeind-malleotrain-ankle',
        'مچ‌بند طبی تثبیت‌کننده مچ پا باوئرفیند',
        'Bauerfeind',
        'محافظ مفصل',
        'پدل و دویدن',
        '["racket_court","endurance_gps","rehab_physio"]',
        '["مچ پا"]',
        2350000,
        2650000,
        '۲٬۳۵۰٬۰۰۰ تومان',
        4.9,
        14,
        'تایید پزشک ارتوپد',
        'کاهش ریسک پیچ‌خوردگی مچ پا در تغییر جهت‌های ناگهانی پدل و دویدن روی سطوح ناهموار.',
        '["بافت تنفس‌پذیر سه‌بعدی","پد سیلیکونی ماساژ تاندون","مناسب استفاده داخل کفش ورزشی"]',
        '/images/activity-padel.svg'
    ),
    (
        3,
        'asics-gel-nimbus-26-stability',
        'کفش دویدن استقامتی اسیکس ژل‌نیمبوس ۲۶',
        'ASICS',
        'کفش تخصصی',
        'دویدن',
        '["endurance_gps"]',
        '["زانو","مچ پا"]',
        7900000,
        8500000,
        '۷٬۹۰۰٬۰۰۰ تومان',
        4.8,
        10,
        'جذب ضربه حداکثری',
        'کاهش نیروی G-Force وارده به زانو و مچ پا در مسافت‌های طولانی آسفالت و پارک.',
        '["فوم FF BLAST PLUS ECO","پاشنه PureGEL جاذب شوک","کفی تنفس‌پذیر ارتولایت"]',
        '/images/venue-stadium.svg'
    ),
    (
        4,
        'babolat-elbow-compression-sleeve',
        'آرنج‌بند فشاری ضدلرزش بابولات',
        'Babolat',
        'محافظ مفصل',
        'پدل و تنیس',
        '["racket_court","rehab_physio"]',
        '["شانه و آرنج"]',
        1180000,
        1350000,
        '۱٬۱۸۰٬۰۰۰ تومان',
        4.7,
        25,
        'ویژه ورزش‌های راکتی',
        'جذب ارتعاش ضربه راکت پدل و تنیس برای پیشگیری از آرنج تنیس‌بازان و التهاب تاندون ساعد.',
        '["فشار مدرج پزشکی","بافت ضدتعریق","بدون محدودیت دامنه حرکت"]',
        '/images/activity-padel.svg'
    ),
    (
        5,
        'mcdavid-patella-knee-strap',
        'زانوبند کشکک و تثبیت رباط مک‌دیوید',
        'McDavid',
        'محافظ مفصل',
        'پدل، دویدن و بدنسازی',
        '["racket_court","endurance_gps","strength_hypertrophy","rehab_physio"]',
        '["زانو"]',
        1690000,
        1920000,
        '۱٬۶۹۰٬۰۰۰ تومان',
        4.8,
        22,
        'پیشنهاد بازتوانی',
        'توزیع یکنواخت فشار روی تاندون کشکک هنگام اسکوات، لانج جهشی و اسمش‌های پدل.',
        '["استرپ دوتایی قابل تنظیم","نئوپرن حرارتی درمانی","ثبات جانبی کشکک زانو"]',
        '/images/venue-center.jpg'
    ),
    (
        6,
        'reebok-hiit-speed-rope-mat',
        'پکیج مت ضدلغزش و طناب سرعتی HIIT',
        'Reebok',
        'تجهیزات تمرینی',
        'HIIT و تاباتا',
        '["hiit_tabata"]',
        '["زانو","مچ پا"]',
        1450000,
        1650000,
        '۱٬۴۵۰٬۰۰۰ تومان',
        4.7,
        30,
        'مناسب تاباتا',
        'جذب فشار فرود در برپی و اسکات پرشی روی کف سخت با ضخامت استاندارد ۸ میلی‌متر.',
        '["فوم TPE ضدلغزش با چگالی بالا","بلبرینگ فلزی سریع طناب","قابل شست‌وشو و سبک"]',
        '/images/venue-indoor.svg'
    ),
    (
        7,
        'sbd-neoprene-lifting-belt',
        'کمربند بدنسازی و محافظ کمر نئوپرن پاور',
        'SBD',
        'محافظ ستون فقرات',
        'بدنسازی',
        '["strength_hypertrophy"]',
        '["کمر"]',
        2890000,
        3200000,
        '۲٬۸۹۰٬۰۰۰ تومان',
        4.9,
        12,
        'حمایت کمری سنگین',
        'افزایش فشار داخل شکمی و پایداری مهره‌های کمری در ددلیفت، اسکوات و پرس سرشانه.',
        '["عرض یکنواخت ۱۰ سانتی‌متری","قفل ایمنی سریع","دوخت سه‌ردیفه صنعتی"]',
        '/images/venue-indoor.svg'
    ),
    (
        8,
        'rogue-wrist-wraps-pro',
        'مچ‌بند قدرتی و شانه ایمن بدنسازی روگ',
        'Rogue',
        'محافظ مفصل',
        'بدنسازی و HIIT',
        '["strength_hypertrophy","hiit_tabata"]',
        '["شانه و آرنج"]',
        890000,
        1050000,
        '۸۹۰٬۰۰۰ تومان',
        4.8,
        35,
        'حمایت مچ و ساعد',
        'تثبیت راستای مچ دست در حرکات پرسی و جلوگیری از انتقال فشار به آرنج و شانه.',
        '["الاستیک ترکیبی با استحکام بالا","حلقه شست تقویت‌شده","چسب صنعتی بادوام"]',
        '/images/venue-center.jpg'
    ),
    (
        9,
        'triggerpoint-grid-foam-roller',
        'فوم رولر ریکاوری عضلانی تریگرپوینت',
        'TriggerPoint',
        'ریکاوری و موبیلیتی',
        'یوگا و تندرستی',
        '["mobility_recovery","rehab_physio","endurance_gps"]',
        '["کمر","زانو"]',
        1750000,
        1980000,
        '۱٬۷۵۰٬۰۰۰ تومان',
        4.9,
        24,
        'ریکاوری فاسیا',
        'آزادسازی گره‌های عضلانی کمر، همسترینگ و باند ایلیوتیبیال پس از تمرینات استقامتی.',
        '["الگوی چندسطحی شبه‌انگشت","هسته توخالی مقاوم تا ۲۲۰ کیلوگرم","افزایش جریان خون موضعی"]',
        '/images/activity-wellness.jpg'
    ),
    (
        10,
        'theraband-clx-rehab-kit',
        'ست کش مقاومتی فیزیوتراپی شانه و زانو تراباند',
        'TheraBand',
        'تجهیزات بازتوانی',
        'بازتوانی',
        '["rehab_physio","mobility_recovery"]',
        '["شانه و آرنج","زانو","مچ پا"]',
        980000,
        1150000,
        '۹۸۰٬۰۰۰ تومان',
        4.9,
        40,
        'پروتکل کلینیکی',
        'ست ۳ سطح مقاومت سبک تا متوسط برای تقویت تدریجی روتاتور کاف، زانو و مچ پا در فاز بازتوانی.',
        '["بدون لاتکس و ضدحساسیت","دارای حلقه‌های شماره‌دار چسبنده","راهنمای تصویری حرکات فیزیوتراپی"]',
        '/images/activity-wellness.jpg'
    ),
    (
        11,
        'garmin-hrm-spo2-band',
        'مچ‌بند هوشمند پایش ضربان و اکسیژن خون گارمین فیت',
        'Garmin',
        'سنسور و پایش',
        'همه رشته‌ها',
        '["endurance_gps","hiit_tabata","racket_court","strength_hypertrophy","mobility_recovery","rehab_physio"]',
        '["پایش ضربان"]',
        5400000,
        5950000,
        '۵٬۴۰۰٬۰۰۰ تومان',
        4.8,
        15,
        'هشدار ناهنجاری زنده',
        'پایش پیوسته ضربان قلب، SpO2 و لرزش هشدار در لحظه عبور از آستانه مجاز پزشکی.',
        '["سنسور اپتیکال نسل جدید","تخمین مداوم اکسیژن خون","باتری ۷ روزه با همگام‌سازی خودکار"]',
        '/images/venue-center.jpg'
    ),
    (
        12,
        'babolat-padel-grip-shock-absorber',
        'گریپ ضربه‌گیر ضدتورم ساعد و شانه پدل',
        'Babolat',
        'تجهیزات راکتی',
        'پدل',
        '["racket_court"]',
        '["شانه و آرنج"]',
        620000,
        750000,
        '۶۲۰٬۰۰۰ تومان',
        4.7,
        45,
        'تجهیز ضروری پدل',
        'کاهش انتقال شوک و ارتعاش ضربات پرفشار شیشه و اسمش به آرنج و مفصل شانه.',
        '["فوم ژله‌ای ضدلغزش","جذب رطوبت سریع","نصب آسان روی دسته انواع راکت پدل"]',
        '/images/activity-padel.svg'
    )
ON CONFLICT(id) DO NOTHING;

-- Sample Training Telemetry Sessions for User #1 (id 1..2)
INSERT INTO training_telemetry_sessions (
    id, user_id, client_local_id, workout_id, training_mode, sport, title,
    started_at, ended_at, duration_sec, sensor_permissions_json,
    avg_hr, max_hr, est_spo2, peak_g_force, avg_cadence, steps_count,
    distance_km, calories_kcal, strain_score, anomaly_detected, anomaly_summary,
    vital_samples_json, summary_metrics_json, device_source
)
VALUES
    (
        1,
        1,
        'seed-telemetry-run-001',
        1,
        'endurance_gps',
        'دویدن',
        'تله‌متری تمپو صبحگاهی پارک ملت',
        datetime('now', '-1 days', '-31 minutes'),
        datetime('now', '-1 days'),
        1860,
        '{"granted":true,"location":true,"motion":true,"heart_rate":true,"activity":true}',
        156,
        175,
        98.2,
        1.65,
        174,
        5400,
        6.4,
        495,
        76,
        0,
        '',
        '[{"timestamp_sec":0,"hr":124,"spo2":98.5,"g_force":1.1,"cadence":166,"speed_kmh":10.8,"lat":35.78175,"lng":51.413588},{"timestamp_sec":600,"hr":155,"spo2":98.2,"g_force":1.5,"cadence":174,"speed_kmh":12.3,"lat":35.785611,"lng":51.412292},{"timestamp_sec":1200,"hr":166,"spo2":98.0,"g_force":1.65,"cadence":176,"speed_kmh":12.6,"lat":35.781278,"lng":51.408726},{"timestamp_sec":1860,"hr":158,"spo2":98.1,"g_force":1.35,"cadence":172,"speed_kmh":12.0,"lat":35.78175,"lng":51.413588}]',
        '{"avg_pace_sec_per_km":290,"elevation_gain_m":68,"hr_zone_peak":"Z4"}',
        'phone_sensors'
    ),
    (
        2,
        1,
        'seed-telemetry-padel-002',
        6,
        'racket_court',
        'پدل',
        'تله‌متری مسابقه پدل و اسمش سعادت‌آباد',
        datetime('now', '-7 days', '-60 minutes'),
        datetime('now', '-7 days'),
        3600,
        '{"granted":true,"location":true,"motion":true,"heart_rate":true,"activity":true}',
        146,
        172,
        97.6,
        2.74,
        132,
        4820,
        2.6,
        540,
        82,
        1,
        'ثبت شتاب ناگهانی ۲.۷۴G در تغییر جهت جانبی و فشار به زانو/مچ پا',
        '[{"timestamp_sec":0,"hr":118,"spo2":98.4,"g_force":1.2,"cadence":110,"speed_kmh":4.5,"lat":35.78285,"lng":51.37736},{"timestamp_sec":1500,"hr":154,"spo2":97.8,"g_force":2.1,"cadence":136,"speed_kmh":7.8,"lat":35.783448,"lng":51.377161},{"timestamp_sec":2420,"hr":172,"spo2":97.4,"g_force":2.74,"cadence":144,"speed_kmh":9.4,"lat":35.78409,"lng":51.375851},{"timestamp_sec":3600,"hr":134,"spo2":97.9,"g_force":1.15,"cadence":104,"speed_kmh":3.2,"lat":35.78285,"lng":51.37736}]',
        '{"lateral_bursts":28,"impact_events":1,"court_surface":"چمن مصنوعی پدل"}',
        'phone_sensors'
    )
ON CONFLICT(id) DO NOTHING;

-- Sample Injury Report with Doctor Response for User #1
INSERT INTO injury_reports (
    id, athlete_user_id, doctor_user_id, telemetry_session_id, client_local_id,
    training_mode, sport, injured_area, severity, pain_level, trigger_type, description,
    peak_g_force, hr_at_incident, gps_lat, gps_lng,
    attached_telemetry_json, attached_health_snapshot_json,
    status, doctor_diagnosis, doctor_rehab_plan, rest_days,
    safe_max_hr, safe_max_g_force, recommended_gear_ids_json, responded_at, created_at
)
VALUES (
    1,
    1,
    102,
    2,
    'seed-injury-padel-001',
    'racket_court',
    'پدل',
    'زانو و مچ پا',
    'moderate',
    5,
    'sensor_impact',
    'هنگام اسپرینت جانبی برای توپ شیشه، ضربه ۲.۷۴G و درد خفیف در قسمت خارجی زانو و مچ پای راست احساس شد.',
    2.74,
    172,
    35.78409,
    51.375851,
    '{"session_id":2,"training_mode":"racket_court","avg_hr":146,"max_hr":172,"est_spo2":97.6,"peak_g_force":2.74,"duration_sec":3600}',
    '{"age":28,"weight_kg":74.5,"resting_hr":61,"max_hr":188,"latest_readiness_score":84}',
    'in_rehab',
    'کشیدگی خفیف رباط جانبی مچ پا همراه با التهاب تاندون کشکک زانو در اثر تغییر جهت پرشتاب',
    '۵ روز استراحت نسبی از پرش و اسپرینت، یخ‌درمانی ۱۵ دقیقه‌ای روزی ۲ بار، تمرین ایزومتریک عضله چهارسر ران با زانوبند و بازگشت کنترل‌شده در حالت بازتوانی با سقف ضربان ۱۳۵.',
    5,
    135,
    1.8,
    '[2,5]',
    datetime('now', '-2 days'),
    datetime('now', '-3 days')
)
ON CONFLICT(id) DO NOTHING;
