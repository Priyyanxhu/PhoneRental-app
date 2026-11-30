const fs = require('fs');
const os = require('os');
const path = require('path');
const { v4: uuidv4 } = require('uuid');

const DEFAULT_STORE_PATH = path.resolve(__dirname, '..', '..', '.local_dev_db.json');

function resolveStorePath() {
  const override = String(process.env.LOCAL_DB_PATH || '').trim();
  if (override) return path.resolve(override);
  if (process.env.VERCEL) return path.join(os.tmpdir(), 'phonerent_local_dev_db.json');
  return DEFAULT_STORE_PATH;
}

const DEFAULT_PHONE_MODELS = [
  {
    id: 'phone-ip16pm',
    brand: 'Apple',
    model: 'iPhone 16 Pro Max',
    category: 'Flagship',
    basePricePerDay: 149,
    baseMonthlyRent: 4470,
    securityDeposit: 15000,
    images: ['/images/phones/phone_iphone16_promax.png'],
    imageUrl: '/images/phones/phone_iphone16_promax.png',
    ramOptions: ['8 GB'],
    storageOptions: ['256 GB', '512 GB', '1 TB'],
    colorOptions: ['Desert Titanium', 'Natural Titanium', 'White Titanium', 'Black Titanium'],
    description: 'Apple A18 Pro Bionic, 48MP Fusion Camera, Grade A+ condition.',
    specs: { ram: '8GB', storage: '256GB / 512GB / 1TB', battery: '4685 mAh', display: '6.9" Super Retina XDR 120Hz' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: 'phone-ip16p',
    brand: 'Apple',
    model: 'iPhone 16 Pro',
    category: 'Flagship',
    basePricePerDay: 139,
    baseMonthlyRent: 4170,
    securityDeposit: 14000,
    images: ['/images/phones/phone_iphone16_pro.png'],
    imageUrl: '/images/phones/phone_iphone16_pro.png',
    ramOptions: ['8 GB'],
    storageOptions: ['128 GB', '256 GB', '512 GB', '1 TB'],
    colorOptions: ['Desert Titanium', 'Natural Titanium', 'White Titanium', 'Black Titanium'],
    description: 'Apple A18 Pro Bionic, 48MP Fusion Camera with 5x Telephoto.',
    specs: { ram: '8GB', storage: '128GB / 256GB / 512GB / 1TB', battery: '3582 mAh', display: '6.3" Super Retina XDR 120Hz' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: 'device-samsung-galaxy-s26-ultra-5g',
    brand: 'Samsung',
    model: 'Galaxy S26 Ultra 5G',
    category: 'Ultra Flagship',
    basePricePerDay: 149,
    baseMonthlyRent: 3999,
    securityDeposit: 7999,
    images: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10'],
    imageUrl: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10',
    ramOptions: ['12 GB', '16 GB'],
    storageOptions: ['256 GB', '512 GB', '1 TB'],
    colorOptions: ['Titanium Gray', 'Titanium Black', 'Titanium Violet'],
    description: 'Samsung Galaxy S26 Ultra 5G featuring Snapdragon 8 Elite, 200MP camera, S-Pen.',
    specs: { ram: '12GB / 16GB', storage: '256GB / 512GB / 1TB', battery: '5400 mAh', display: '6.8" Dynamic AMOLED 2X 120Hz' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: '57c9ff0a-a7b1-450c-bcbe-9d99e8201a68',
    brand: 'OnePlus',
    model: 'OnePlus Nord 6 5G',
    category: 'Mid-Range',
    basePricePerDay: 85,
    baseMonthlyRent: 2550,
    securityDeposit: 5100,
    images: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10'],
    imageUrl: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10',
    ramOptions: ['8 GB', '12 GB'],
    storageOptions: ['128 GB', '256 GB'],
    colorOptions: ['Obsidian Black', 'Celadon Marble'],
    description: 'OnePlus Nord 6 5G with fast AMOLED display and SUPERVOOC charging.',
    specs: { ram: '8GB / 12GB', storage: '128GB / 256GB', battery: '5500 mAh', display: '6.74" AMOLED 120Hz' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: 'device-google-pixel-11-pro-xl-5g',
    brand: 'Google',
    model: 'Pixel 11 Pro XL 5G',
    category: 'Ultra Flagship',
    basePricePerDay: 129,
    baseMonthlyRent: 3870,
    securityDeposit: 7740,
    images: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10'],
    imageUrl: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10',
    ramOptions: ['16 GB'],
    storageOptions: ['128 GB', '256 GB', '512 GB', '1 TB'],
    colorOptions: ['Obsidian', 'Porcelain', 'Hazel'],
    description: 'Google Pixel 11 Pro XL 5G with Tensor AI and Pro Triple Camera.',
    specs: { ram: '16GB', storage: '128GB / 256GB / 512GB / 1TB', battery: '5200 mAh', display: '6.8" Super Actua OLED' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: 'device-vivo-vivo-x300-ultra-5g',
    brand: 'Vivo',
    model: 'Vivo X300 ultra 5G',
    category: 'Ultra Flagship',
    basePricePerDay: 139,
    baseMonthlyRent: 3999,
    securityDeposit: 7999,
    images: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10'],
    imageUrl: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10',
    ramOptions: ['12 GB', '16 GB'],
    storageOptions: ['256 GB', '512 GB', '1 TB'],
    colorOptions: ['Victory Green', 'Titanium Black'],
    description: 'Vivo X300 ultra 5G with ZEISS APO Telephoto and flagship imaging hardware.',
    specs: { ram: '16GB', storage: '512GB', battery: '6200 mAh', display: '6.82" 2K 120Hz LTPO AMOLED' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: '10c851c4-fd8e-4c88-b8d1-ddfac67cba54',
    brand: 'Xiaomi',
    model: 'Xiaomi 17 Ultra 5G',
    category: 'Ultra Flagship',
    basePricePerDay: 129,
    baseMonthlyRent: 3870,
    securityDeposit: 7740,
    images: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcToVo3xMA4X0KSrN3-ZeJQ7aJrUNds-CQO-xA8VBFLU4Q&s=10'],
    imageUrl: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcToVo3xMA4X0KSrN3-ZeJQ7aJrUNds-CQO-xA8VBFLU4Q&s=10',
    ramOptions: ['16 GB'],
    storageOptions: ['512 GB', '1 TB'],
    colorOptions: ['Black', 'White'],
    description: 'Xiaomi 17 Ultra 5G with Leica Summilux lenses and Dragon Crystal Glass.',
    specs: { ram: '16GB', storage: '512GB', battery: '6100 mAh', display: '6.73" 2K OLED 120Hz' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
  {
    id: 'device-iqoo-iqoo-15r-5g',
    brand: 'iQOO',
    model: 'IQOO 15R 5G',
    category: 'Flagship Performance',
    basePricePerDay: 89,
    baseMonthlyRent: 2499,
    securityDeposit: 4999,
    images: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10'],
    imageUrl: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10',
    ramOptions: ['8 GB', '12 GB'],
    storageOptions: ['256 GB', '512 GB'],
    colorOptions: ['Triumph Silver', 'Obsidian Black'],
    description: 'IQOO 15R 5G with flagship Snapdragon gaming engine and 144Hz AMOLED display.',
    specs: { ram: '12GB', storage: '256GB', battery: '6500 mAh', display: '6.78" 1.5K 144Hz AMOLED' },
    isActive: true,
    createdAt: new Date().toISOString(),
    updatedAt: new Date().toISOString(),
  },
];

const DEFAULT_REAL_LISTINGS = [
  {
    id: 'listing-real-101',
    lender_id: '00000000-0000-0000-0000-000000000001',
    brand: 'Samsung',
    model: 'Galaxy S26 Ultra 5G',
    imei: '358921098472910',
    purchase_date: '2024-08-15',
    purchase_price: 129999,
    condition_grade: 'excellent',
    base_monthly_rent: 4900,
    buyout_price: 99999,
    photos: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10'],
    box_photo_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10',
    box_verification_status: 'approved',
    is_manual_entry: false,
    status: 'active',
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'listing-real-102',
    lender_id: '00000000-0000-0000-0000-000000000001',
    brand: 'Apple',
    model: 'iPhone 16 Pro Max',
    imei: '359812048591024',
    purchase_date: '2024-09-20',
    purchase_price: 144900,
    condition_grade: 'excellent',
    base_monthly_rent: 5500,
    buyout_price: 114900,
    photos: ['https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop'],
    box_photo_url: 'https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop',
    box_verification_status: 'approved',
    is_manual_entry: false,
    status: 'active',
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'listing-real-103',
    lender_id: '00000000-0000-0000-0000-000000000001',
    brand: 'Google',
    model: 'Pixel 11 Pro XL 5G',
    imei: '354891029481029',
    purchase_date: '2024-08-25',
    purchase_price: 124999,
    condition_grade: 'excellent',
    base_monthly_rent: 4650,
    buyout_price: 89999,
    photos: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10'],
    box_photo_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10',
    box_verification_status: 'approved',
    is_manual_entry: false,
    status: 'active',
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'listing-real-104',
    lender_id: '00000000-0000-0000-0000-000000000001',
    brand: 'OnePlus',
    model: 'OnePlus Nord 6 5G',
    imei: '352981048201948',
    purchase_date: '2024-10-05',
    purchase_price: 69999,
    condition_grade: 'excellent',
    base_monthly_rent: 3350,
    buyout_price: 49999,
    photos: ['https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10'],
    box_photo_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10',
    box_verification_status: 'approved',
    is_manual_entry: false,
    status: 'active',
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
];

const DEFAULT_SUPPORT_TICKETS = [
  {
    id: 'tkt-1001',
    user_id: '11111111-1111-1111-1111-111111111111',
    user_name: 'Demo User',
    user_email: 'demo@phonerent.app',
    user_phone: '9999999999',
    subject: 'Question regarding 30% age discount on iPhone 15 Pro',
    category: 'rental',
    priority: 'medium',
    status: 'in_progress',
    escalated: true,
    created_at: new Date(Date.now() - 3600000 * 4).toISOString(),
    updated_at: new Date(Date.now() - 3600000 * 1).toISOString(),
  },
  {
    id: 'tkt-1002',
    user_id: '11111111-1111-1111-1111-111111111111',
    user_name: 'Rahul Sharma',
    user_email: 'rahul.s@example.com',
    user_phone: '9876543210',
    subject: 'Urgent: Address change for upcoming courier delivery',
    category: 'delivery',
    priority: 'urgent',
    status: 'open',
    escalated: true,
    created_at: new Date(Date.now() - 3600000 * 2).toISOString(),
    updated_at: new Date(Date.now() - 3600000 * 2).toISOString(),
  },
  {
    id: 'tkt-1003',
    user_id: '11111111-1111-1111-1111-111111111111',
    user_name: 'Sneha Verma',
    user_email: 'sneha.v@example.com',
    user_phone: '9812345678',
    subject: 'KYC Aadhaar verification status check',
    category: 'kyc',
    priority: 'low',
    status: 'resolved',
    escalated: false,
    created_at: new Date(Date.now() - 3600000 * 24).toISOString(),
    updated_at: new Date(Date.now() - 3600000 * 6).toISOString(),
  }
];

const DEFAULT_SUPPORT_MESSAGES = [
  {
    id: 'msg-101',
    ticket_id: 'tkt-1001',
    sender_role: 'user',
    sender_name: 'Demo User',
    message: 'Hello, if the iPhone 15 was purchased 9 months ago, does the 30% discount automatically apply on the monthly rent?',
    created_at: new Date(Date.now() - 3600000 * 4).toISOString(),
  },
  {
    id: 'msg-102',
    ticket_id: 'tkt-1001',
    sender_role: 'bot',
    sender_name: 'PhoneRent AI',
    message: 'Yes! Phones older than 8 months automatically receive a 30% discount off the base tier rent. Your monthly rate will be ₹2,100 instead of ₹3,000.',
    created_at: new Date(Date.now() - 3600000 * 4 + 2000).toISOString(),
  },
  {
    id: 'msg-103',
    ticket_id: 'tkt-1001',
    sender_role: 'user',
    sender_name: 'Demo User',
    message: 'Can I confirm with a human agent if the insurance premium changes?',
    created_at: new Date(Date.now() - 3600000 * 2).toISOString(),
  },
  {
    id: 'msg-104',
    ticket_id: 'tkt-1001',
    sender_role: 'admin',
    sender_name: 'PhoneRent Support Desk',
    message: 'Hi Demo User! Great question. The PhoneRent Shield insurance is calculated at 5% of your final discounted rent, so you only pay ₹105/month for comprehensive damage protection! Let us know if you would like us to reserve the device.',
    created_at: new Date(Date.now() - 3600000 * 1).toISOString(),
  },
  {
    id: 'msg-201',
    ticket_id: 'tkt-1002',
    sender_role: 'user',
    sender_name: 'Rahul Sharma',
    message: 'Hi, I need to update my delivery address to Bandra West before the courier partner is dispatched. Please help!',
    created_at: new Date(Date.now() - 3600000 * 2).toISOString(),
  },
  {
    id: 'msg-202',
    ticket_id: 'tkt-1002',
    sender_role: 'bot',
    sender_name: 'PhoneRent AI',
    message: 'I have logged your request and alerted our logistics desk. An agent is reviewing your shipment address now.',
    created_at: new Date(Date.now() - 3600000 * 2 + 1000).toISOString(),
  },
  {
    id: 'msg-301',
    ticket_id: 'tkt-1003',
    sender_role: 'user',
    sender_name: 'Sneha Verma',
    message: 'Hi, I uploaded my Aadhaar card 2 hours ago. Has it been verified?',
    created_at: new Date(Date.now() - 3600000 * 24).toISOString(),
  },
  {
    id: 'msg-302',
    ticket_id: 'tkt-1003',
    sender_role: 'admin',
    sender_name: 'PhoneRent Support Desk',
    message: 'Hello Sneha! Your KYC documents have been reviewed and approved. Your account is active and you can proceed with renting smartphones.',
    created_at: new Date(Date.now() - 3600000 * 6).toISOString(),
  }
];

const DEFAULT_BANNERS = [
  {
    id: 'banner-01',
    title: 'Monsoon Mega Rental Fest',
    subtitle: 'Flat ₹500 off on Flagship Apple & Samsung Rentals • Use Code: MONSOON500',
    badge: 'LIMITED OFFER',
    bg_color: 'navy', // Option 1: navy (#0F172A)
    image_url: '/images/phones/phone_iphone16_promax.png',
    has_arrow: true,
    link_type: 'custom_page',
    link_target: 'monsoon-sale',
    is_active: true,
    sort_order: 1,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'banner-02',
    title: 'Zero Deposit & 100% Escrow Shield',
    subtitle: 'Rent verified flagships with instant KYC & safe doorstep verification',
    badge: 'VERIFIED ESCROW',
    bg_color: 'green', // Option 2: green (#16A34A)
    image_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10',
    has_arrow: true,
    link_type: 'custom_page',
    link_target: 'zero-deposit-guarantee',
    is_active: true,
    sort_order: 2,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'banner-03',
    title: 'Pro Gaming & Creator Lineup',
    subtitle: 'Snapdragon 8 Elite beasts starting ₹1,499/mo with zero lock-in commitment',
    badge: 'NEW ARRIVAL',
    bg_color: 'white', // Option 3: white (#FFFFFF)
    image_url: '/images/phones/phone_iqoo_13.png',
    has_arrow: true,
    link_type: 'custom_page',
    link_target: 'gaming-creators-hub',
    is_active: true,
    sort_order: 3,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
];

const DEFAULT_CUSTOM_PAGES = [
  {
    id: 'page-01',
    slug: 'monsoon-sale',
    title: 'Monsoon Mega Rental Fest 2026',
    subtitle: 'Save up to ₹500/mo on certified Grade A+ smartphones with zero security deposit.',
    hero_image_url: '/images/phones/phone_iphone16_promax.png',
    content: `# Welcome to Monsoon Mega Rental Fest\n\nUpgrade to the latest flagship without buying! Experience Apple iPhone 16 Pro Max, Samsung Galaxy S25 Ultra, and OnePlus 13 with full peace of mind.\n\n### Exclusive Perks:\n- **Instant ₹500 Discount**: Applied on all 3+ month rentals with coupon code **MONSOON500**.\n- **Zero Hidden Charges**: Transparent monthly rental with no security deposit required for KYC-verified users.\n- **Free Doorstep Dispatch**: 24-hour delivery across Mumbai, Delhi, Bengaluru, and Pune.\n- **Complimentary PhoneRent Shield**: Up to ₹10,000 accidental damage coverage included on every order.\n\n### How It Works:\n1. Choose your favorite phone from the catalog.\n2. Complete quick 2-minute Aadhaar verification.\n3. Receive your phone sealed and sanitized at your doorstep.`,
    cta_text: 'Explore Flagship Phones',
    cta_link: 'selection',
    is_published: true,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'page-02',
    slug: 'zero-deposit-guarantee',
    title: 'Zero Deposit & Escrow Protection Program',
    subtitle: 'How PhoneRent protects both renters and device lenders with escrow technology.',
    hero_image_url: 'https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10',
    content: `# 100% Escrow & Zero Deposit Protection\n\nAt PhoneRent, we believe accessing technology should be seamless and risk-free. Our dual-sided escrow model protects both renters and lenders.\n\n### For Renters:\n- **No Massive Upfront Cash**: Rent premium devices without locking up ₹15,000+ security deposits.\n- **Authenticity Guaranteed**: Every device undergoes a 42-point hardware and IMEI audit before dispatch.\n- **Easy Returns & Upgrades**: Swap to a new model at the end of your tenure with single-tap returns.\n\n### For Lenders:\n- **Full Replacement Escrow**: Your hardware collateral is backed by PhoneRent's ₹50 Lakh escrow pool.\n- **Guaranteed Monthly Payouts**: Automated direct bank payouts via Cashfree on the 1st of every month.\n- **Transit & Thefts Covered**: Complete transit tracking with OTP-verified courier handover.`,
    cta_text: 'Rent With Escrow Coverage',
    cta_link: 'selection',
    is_published: true,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
  {
    id: 'page-03',
    slug: 'gaming-creators-hub',
    title: 'High Performance Gaming & Creator Hub',
    subtitle: 'Rent top-tier esports and content creation flagships on flexible 3-6 month terms.',
    hero_image_url: '/images/phones/phone_iqoo_13.png',
    content: `# High Performance Gaming & Content Hub\n\nUnleash maximum frame rates and cinema-grade cameras for streaming, esports tournaments, and 4K HDR video production.\n\n### Featured Hardware Specs:\n- **Snapdragon 8 Elite & Dimensity 9400**: Record-breaking AnTuTu scores exceeding 3,000,000.\n- **144Hz - 165Hz LTPO AMOLED Panels**: Ultra-low touch latency for BGMI, Call of Duty, and Genshin Impact.\n- **Advanced Vapor Chambers**: IceLoop liquid cooling maintaining sub-40°C under extended gaming sessions.\n- **4K 60FPS Dolby Vision**: Broadcast directly to YouTube and Twitch with studio-grade micro-telephoto optics.\n\nRent for a tournament weekend or an entire esports season!`,
    cta_text: 'View Gaming Phones',
    cta_link: 'selection',
    is_published: true,
    created_at: new Date().toISOString(),
    updated_at: new Date().toISOString(),
  },
];

function loadStore() {
  const defaultStore = {
    users: [
      {
        id: '00000000-0000-0000-0000-000000000001',
        email: 'admin@phonerent.app',
        phone: '9000000001',
        password_hash: '$2a$10$u3yj8gaMdXOOdTkfgQs6XuhOexnV9m681Osr8WT6R7vznhiJy1o6y',
        full_name: 'Admin User',
        city: 'Mumbai',
        area: 'Bandra West',
        role: 'both',
        kyc_status: 'verified',
        is_admin: true,
        admin_role: 'super_admin',
        admin_permissions: ['*'],
        is_banned: false,
        ban_reason: null,
        mfa_enabled: false,
        mfa_secret: null,
        mfa_temp_secret: null,
        kyc_document_no: null,
        kyc_document_url: null,
        kyc_selfie_url: null,
        kyc_verified_at: new Date().toISOString(),
        kyc_rejection_reason: null,
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
      },
      {
        id: 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbbb',
        email: 'anupkarmakar207@gmail.com',
        phone: '9820123456',
        password_hash: '$2a$10$u3yj8gaMdXOOdTkfgQs6XuhOexnV9m681Osr8WT6R7vznhiJy1o6y',
        full_name: 'Anup Karmakar (Admin)',
        city: 'Mumbai',
        area: 'Bandra West',
        role: 'both',
        kyc_status: 'verified',
        is_admin: true,
        admin_role: 'super_admin',
        admin_permissions: ['*'],
        is_banned: false,
        ban_reason: null,
        mfa_enabled: false,
        mfa_secret: null,
        mfa_temp_secret: null,
        kyc_document_no: null,
        kyc_document_url: null,
        kyc_selfie_url: null,
        kyc_verified_at: new Date().toISOString(),
        kyc_rejection_reason: null,
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
      },
      {
        id: '11111111-1111-1111-1111-111111111111',
        email: 'demo@phonerent.app',
        phone: '9999999999',
        password_hash: '$2a$10$7EqJtq98hPqEX7fNZaFWoO5l3f3kG6b3F9x8F6Q5L4V1Y2Z3K8S9W',
        full_name: 'Demo User',
        city: 'Mumbai',
        area: 'Andheri West',
        role: 'both',
        kyc_status: 'verified',
        is_admin: false,
        mfa_enabled: false,
        mfa_secret: null,
        mfa_temp_secret: null,
        kyc_document_no: null,
        kyc_document_url: null,
        kyc_selfie_url: null,
        kyc_verified_at: new Date().toISOString(),
        kyc_rejection_reason: null,
        created_at: new Date().toISOString(),
        updated_at: new Date().toISOString(),
      },
    ],
    listings: [...DEFAULT_REAL_LISTINGS],
    contracts: [],
    shipments: [],
    notifications: [],
    phone_models: [...DEFAULT_PHONE_MODELS],
    payments: [],
    conversations: [],
    messages: [],
    referrals: [],
    payouts: [],
    lender_rent_payouts: [],
    disputes: [],
    support_tickets: [...DEFAULT_SUPPORT_TICKETS],
    support_messages: [...DEFAULT_SUPPORT_MESSAGES],
    complaints: [],
    faqs: [],
  };
  try {
    if (fs.existsSync(resolveStorePath())) {
      const parsed = JSON.parse(fs.readFileSync(resolveStorePath(), 'utf8'));
      const store = { ...defaultStore, ...parsed };
      const ensureAdminAccounts = [
        { email: 'admin@phonerent.app', defaultUser: defaultStore.users[0] },
        { email: 'anupkarmakar207@gmail.com', defaultUser: defaultStore.users[1] },
      ];
      for (const item of ensureAdminAccounts) {
        let existingUser = store.users.find((u) => u.email && u.email.toLowerCase() === item.email);
        if (!existingUser) {
          store.users.unshift(item.defaultUser);
        } else {
          existingUser.is_admin = true;
          existingUser.admin_role = 'super_admin';
          existingUser.admin_permissions = ['*'];
          existingUser.is_banned = false;
          if (!existingUser.password_hash) {
            existingUser.password_hash = item.defaultUser.password_hash;
          }
        }
      }
      const demoLocations = {
        'demo@phonerent.app': { city: 'Mumbai', area: 'Andheri West' },
        'admin@phonerent.app': { city: 'Mumbai', area: 'Bandra West' },
        'anupkarmakar207@gmail.com': { city: 'Mumbai', area: 'Bandra West' },
      };
      for (const user of store.users || []) {
        const geo = demoLocations[String(user.email || '').toLowerCase()];
        if (!geo) continue;
        if (!String(user.city || '').trim()) user.city = geo.city;
        if (!String(user.area || '').trim()) user.area = geo.area;
      }
      if (!store.listings || store.listings.length === 0) {
        store.listings = [...DEFAULT_REAL_LISTINGS];
      }
      if (!store.phone_models || store.phone_models.length === 0) {
        store.phone_models = [...DEFAULT_PHONE_MODELS];
      }
      if (!store.support_tickets || store.support_tickets.length === 0) {
        store.support_tickets = [...DEFAULT_SUPPORT_TICKETS];
      }
      if (!store.support_messages || store.support_messages.length === 0) {
        store.support_messages = [...DEFAULT_SUPPORT_MESSAGES];
      }
      if (!store.banners || store.banners.length === 0) {
        store.banners = [...DEFAULT_BANNERS];
      }
      if (!store.custom_pages || store.custom_pages.length === 0) {
        store.custom_pages = [...DEFAULT_CUSTOM_PAGES];
      }
      if (!Array.isArray(store.lender_rent_payouts)) {
        store.lender_rent_payouts = [];
      }
      return store;
    }
  } catch (_) { }
  return defaultStore;
}

function saveStore(store) {
  try {
    fs.writeFileSync(resolveStorePath(), JSON.stringify(store, null, 2), 'utf8');
  } catch (_) { }
}

function executeLocalQuery(rawSql, params = []) {
  const sql = String(rawSql || '').replace(/\s+/g, ' ').trim();
  const upper = sql.toUpperCase();
  const store = loadStore();

  // USERS QUERIES
  if (upper.startsWith('SELECT ID FROM USERS WHERE EMAIL = $1 OR PHONE = $2')) {
    const email = String(params[0] || '').toLowerCase();
    const phone = String(params[1] || '');
    const rows = store.users.filter((u) => u.email.toLowerCase() === email || u.phone === phone).map((u) => ({ id: u.id }));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO USERS')) {
    if (upper.includes('ADMIN_ROLE') || upper.includes('ADMIN_PERMISSIONS')) {
      const [email, password_hash, full_name, phone, admin_role, admin_permissions] = params;
      const now = new Date().toISOString();
      let parsedPerms = admin_permissions;
      if (typeof parsedPerms === 'string') {
        try { parsedPerms = JSON.parse(parsedPerms); } catch { parsedPerms = []; }
      }
      const user = {
        id: uuidv4(),
        email: String(email).toLowerCase(),
        phone: String(phone || ''),
        password_hash,
        full_name: full_name || 'Admin Member',
        role: 'both',
        kyc_status: 'verified',
        is_admin: true,
        admin_role: admin_role || 'operations_admin',
        admin_permissions: Array.isArray(parsedPerms) ? parsedPerms : ['dashboard'],
        is_banned: false,
        created_at: now,
        updated_at: now,
      };
      store.users = store.users || [];
      store.users.push(user);
      saveStore(store);
      const { password_hash: _ph, ...publicUser } = user;
      return { rows: [publicUser], rowCount: 1 };
    }
    const [email, phone, password_hash, role, full_name] = params;
    const now = new Date().toISOString();
    const user = {
      id: uuidv4(),
      email: String(email).toLowerCase(),
      phone: String(phone),
      password_hash,
      full_name,
      role: role || 'both',
      kyc_status: 'pending',
      is_admin: false,
      mfa_enabled: false,
      mfa_secret: null,
      mfa_temp_secret: null,
      kyc_document_no: null,
      kyc_document_url: null,
      kyc_selfie_url: null,
      kyc_verified_at: null,
      kyc_rejection_reason: null,
      created_at: now,
      updated_at: now,
    };
    store.users.push(user);
    // Seed a welcome notification for new users
    store.notifications.push({
      id: uuidv4(),
      user_id: user.id,
      title: 'Welcome to PhoneRent!',
      body: 'Account created! Start renting or listing smartphones right away.',
      type: 'system',
      read_at: null,
      created_at: now,
    });
    saveStore(store);
    const { password_hash: _ph, ...publicUser } = user;
    return { rows: [publicUser], rowCount: 1 };
  }

  if (upper.startsWith('SELECT ID FROM USERS WHERE LOWER(EMAIL) = $1 AND ID <> $2')) {
    const email = String(params[0] || '').toLowerCase();
    const excludeId = params[1];
    const rows = store.users.filter((u) => u.email.toLowerCase() === email && u.id !== excludeId);
    return { rows: rows.map((u) => ({ id: u.id })), rowCount: rows.length };
  }

  if (upper.startsWith('SELECT ID FROM USERS WHERE PHONE = $1 AND ID <> $2')) {
    const phone = String(params[0] || '').trim();
    const excludeId = params[1];
    const rows = store.users.filter((u) => String(u.phone || '').trim() === phone && u.id !== excludeId);
    return { rows: rows.map((u) => ({ id: u.id })), rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM USERS WHERE EMAIL = $1') || (upper.startsWith('SELECT ') && upper.includes('FROM USERS WHERE LOWER(EMAIL) = $1'))) {
    const email = String(params[0] || '').toLowerCase();
    const rows = store.users.filter((u) => u.email.toLowerCase() === email);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('UPDATE USERS SET PASSWORD_HASH = $1') && upper.includes('WHERE ID = $2')) {
    const [newHash, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      u.password_hash = newHash;
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('SELECT * FROM USERS WHERE PHONE = $1')) {
    const phone = String(params[0] || '').trim();
    const rows = store.users.filter((u) => String(u.phone || '').trim() === phone);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT ') && upper.includes('FROM USERS WHERE ID = $1')) {
    const userId = params[0];
    const rows = store.users.filter((u) => u.id === userId);
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM USERS') && upper.includes('IS_ADMIN = TRUE')) {
    const rows = (store.users || [])
      .filter((u) => Boolean(u.is_admin))
      .map((u) => ({
        id: u.id,
        email: u.email,
        phone: u.phone || '',
        full_name: u.full_name || 'Admin',
        is_admin: true,
        admin_role: u.admin_role || 'super_admin',
        admin_permissions: Array.isArray(u.admin_permissions) ? u.admin_permissions : (u.admin_role === 'super_admin' ? ['*'] : []),
        is_banned: Boolean(u.is_banned),
        created_at: u.created_at,
        updated_at: u.updated_at || u.created_at,
      }))
      .sort((a, b) => new Date(a.created_at) - new Date(b.created_at));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT ID, EMAIL, PHONE, FULL_NAME, KYC_STATUS, KYC_DOCUMENT_URL, KYC_SELFIE_URL, CREATED_AT FROM USERS')) {
    const rows = store.users
      .filter((u) => String(u.kyc_status || '').toLowerCase() === 'pending')
      .sort((a, b) => new Date(a.created_at) - new Date(b.created_at))
      .map((u) => ({
        id: u.id,
        email: u.email,
        phone: u.phone,
        full_name: u.full_name,
        kyc_status: u.kyc_status,
        kyc_document_url: u.kyc_document_url || null,
        kyc_selfie_url: u.kyc_selfie_url || null,
        created_at: u.created_at,
      }));
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('COUNT(DISTINCT L.ID)') && upper.includes('FROM USERS U')) {
    const listings = store.listings || [];
    const contracts = store.contracts || [];
    const txns = store.transactions || store.payments || [];
    const amountOf = (t) => Number(t.amount || 0) + Number(t.late_fee || 0);
    const rows = store.users.map((u) => {
      const paidAsLender = txns.filter((t) => t.status === 'paid' && t.lender_id === u.id);
      const paidAsRenter = txns.filter((t) => t.status === 'paid' && t.renter_id === u.id);
      const dueAsRenter = txns.filter((t) => ['pending', 'late', 'failed'].includes(t.status) && t.renter_id === u.id);
      return {
        id: u.id,
        email: u.email,
        phone: u.phone,
        full_name: u.full_name,
        role: u.role,
        kyc_status: u.kyc_status,
        is_admin: Boolean(u.is_admin),
        city: u.city || null,
        area: u.area || null,
        created_at: u.created_at,
        updated_at: u.updated_at || null,
        upi_id: u.upi_id || null,
        bank_account_no: u.bank_account_no || null,
        ifsc_code: u.ifsc_code || null,
        account_holder_name: u.account_holder_name || null,
        kyc_document_no: u.kyc_document_no || null,
        kyc_document_url: u.kyc_document_url || null,
        kyc_selfie_url: u.kyc_selfie_url || null,
        kyc_verified_at: u.kyc_verified_at || null,
        kyc_rejection_reason: u.kyc_rejection_reason || null,
        mfa_enabled: Boolean(u.mfa_enabled),
        user_code: 'PR-USR-' + String(u.id).toUpperCase().slice(0, 8),
        listings_count: listings.filter((l) => l.lender_id === u.id).length,
        contracts_as_lender: contracts.filter((c) => c.lender_id === u.id).length,
        contracts_as_renter: contracts.filter((c) => c.renter_id === u.id).length,
        rent_received: paidAsLender.reduce((s, t) => s + amountOf(t), 0),
        rent_paid: paidAsRenter.reduce((s, t) => s + amountOf(t), 0),
        rent_due: dueAsRenter.reduce((s, t) => s + amountOf(t), 0),
      };
    }).sort((a, b) => new Date(b.created_at) - new Date(a.created_at));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('UPDATE USERS SET KYC_STATUS = $1')) {
    const [status, reason, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.kyc_status = status;
    u.kyc_rejection_reason = reason || null;
    u.kyc_verified_at = status === 'verified' ? new Date().toISOString() : null;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id, email: u.email, full_name: u.full_name, kyc_status: u.kyc_status }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET MFA_TEMP_SECRET')) {
    const [tempSecret, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.mfa_temp_secret = tempSecret;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET MFA_SECRET')) {
    const [secret, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.mfa_secret = secret;
    u.mfa_temp_secret = null;
    u.mfa_enabled = true;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id, mfa_enabled: true }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET MFA_ENABLED = FALSE')) {
    const [userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (!u) return { rows: [], rowCount: 0 };
    u.mfa_enabled = false;
    u.mfa_secret = null;
    u.mfa_temp_secret = null;
    u.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: u.id, mfa_enabled: false }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET KYC_DOCUMENT_NO')) {
    const [docNo, docUrl, selfieUrl, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      u.kyc_document_no = docNo;
      u.kyc_document_url = docUrl;
      u.kyc_selfie_url = selfieUrl;
      u.kyc_status = 'pending';
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('UPDATE USERS SET UPI_ID = COALESCE')) {
    const hasBankName = upper.includes('BANK_NAME = COALESCE');
    const [upiId, bankName, bankNo, ifsc, holderName, userId] = hasBankName
      ? params
      : [params[0], null, params[1], params[2], params[3], params[4]];
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      if (upiId) u.upi_id = upiId;
      if (bankName) u.bank_name = bankName;
      if (bankNo) u.bank_account_no = bankNo;
      if (ifsc) u.ifsc_code = ifsc;
      if (holderName) u.account_holder_name = holderName;
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('UPDATE USERS SET DELIVERY_RECIPIENT') || (upper.includes('UPDATE USERS SET') && upper.includes('DELIVERY_ADDRESS ='))) {
    const [recipient, address, landmark, city, state, pincode, phone, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      if (recipient !== undefined) u.delivery_recipient = recipient || null;
      if (address !== undefined) u.delivery_address = address || null;
      if (landmark !== undefined) u.delivery_landmark = landmark || null;
      if (city !== undefined) u.delivery_city = city || null;
      if (state !== undefined) u.delivery_state = state || null;
      if (pincode !== undefined) u.delivery_pincode = pincode || null;
      if (phone !== undefined) u.delivery_phone = phone || null;
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('UPDATE USERS SET FULL_NAME = COALESCE') || (upper.includes('UPDATE USERS SET') && upper.includes('FULL_NAME ='))) {
    const [fullName, phone, email, photoUrl, userId] = params;
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      if (fullName) u.full_name = String(fullName).trim();
      if (phone) u.phone = String(phone).trim();
      if (email) u.email = String(email).trim().toLowerCase();
      if (photoUrl) u.profile_photo_url = photoUrl;
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // NOTIFICATIONS: single insert (notify() service)
  if (upper.startsWith('INSERT INTO NOTIFICATIONS') && !upper.includes('SELECT')) {
    const [user_id, title, body, type] = params;
    const n = {
      id: uuidv4(),
      user_id,
      title,
      body: body || '',
      type: type || 'system',
      read_at: null,
      created_at: new Date().toISOString()
    };
    store.notifications = store.notifications || [];
    store.notifications.push(n);
    saveStore(store);
    return { rows: [n], rowCount: 1 };
  }

  // NOTIFICATIONS QUERIES
  if (upper.includes('FROM NOTIFICATIONS WHERE USER_ID = $1')) {
    const userId = params[0];
    const rows = store.notifications
      .filter((n) => n.user_id === userId)
      .sort((a, b) => String(b.created_at).localeCompare(String(a.created_at)))
      .slice(0, 100);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('UPDATE NOTIFICATIONS SET READ_AT') && upper.includes('WHERE ID = $1 AND USER_ID = $2')) {
    const [id, userId] = params;
    const n = store.notifications.find((x) => x.id === id && x.user_id === userId);
    if (!n) return { rows: [], rowCount: 0 };
    n.read_at = n.read_at || new Date().toISOString();
    saveStore(store);
    return { rows: [{ id: n.id, read_at: n.read_at }], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE NOTIFICATIONS SET READ_AT') && upper.includes('WHERE USER_ID = $1')) {
    const userId = params[0];
    let updated = 0;
    const now = new Date().toISOString();
    store.notifications.forEach((n) => {
      if (n.user_id === userId && !n.read_at) {
        n.read_at = now;
        updated++;
      }
    });
    saveStore(store);
    return { rows: [], rowCount: updated };
  }

  // TRANSACTION CONTROLS
  if (upper === 'BEGIN' || upper === 'COMMIT' || upper === 'ROLLBACK') {
    return { rows: [], rowCount: 0 };
  }

  // AGGREGATE COUNTS & FINANCIALS
  if (upper.includes('TOTAL_EARNED') && upper.includes('COLLECTED') && upper.includes('WHERE LENDER_ID = $1')) {
    const lenderId = params[0];
    const txns = (store.transactions || store.payments || []).filter((t) => t.lender_id === lenderId);
    const total_earned = txns.reduce((s, t) => s + Number(t.amount || 0), 0);
    const collected = txns.filter((t) => t.status === 'paid').reduce((s, t) => s + Number(t.amount || 0), 0);
    return { rows: [{ total_earned, collected }], rowCount: 1 };
  }

  if (upper.includes('COUNT(*) FILTER') && upper.includes('FROM LISTINGS WHERE LENDER_ID = $1')) {
    const lenderId = params[0];
    const userListings = (store.listings || []).filter((l) => l.lender_id === lenderId);
    const total = userListings.length;
    const active = userListings.filter((l) => l.status === 'active').length;
    const rented = userListings.filter((l) => l.status === 'rented').length;
    const sold = userListings.filter((l) => l.status === 'sold').length;
    return { rows: [{ total, active, rented, sold }], rowCount: 1 };
  }

  if (upper.includes('FROM CONTRACTS WHERE LENDER_ID = $1') && upper.includes("STATUS = 'ACTIVE'")) {
    const lenderId = params[0];
    const count = (store.contracts || []).filter((c) => c.lender_id === lenderId && c.status === 'active').length;
    return { rows: [{ count }], rowCount: 1 };
  }

  if (upper.includes('FROM CONTRACTS WHERE RENTER_ID = $1') && upper.includes("STATUS = 'ACTIVE'")) {
    const renterId = params[0];
    const count = (store.contracts || []).filter((c) => c.renter_id === renterId && c.status === 'active').length;
    return { rows: [{ count }], rowCount: 1 };
  }

  if (upper.includes('FROM TRANSACTIONS WHERE LENDER_ID = $1') && upper.includes("STATUS = 'LATE'")) {
    const lenderId = params[0];
    const lateTxns = (store.transactions || store.payments || []).filter((t) => t.lender_id === lenderId && t.status === 'late');
    const late_fees = lateTxns.reduce((s, t) => s + Number(t.late_fee || 0), 0);
    return { rows: [{ count: lateTxns.length, late_fees }], rowCount: 1 };
  }

  if (upper.includes('FROM CONTRACTS WHERE LENDER_ID = $1') && upper.includes("STATUS = 'SOLD'")) {
    const lenderId = params[0];
    const count = (store.contracts || []).filter((c) => c.lender_id === lenderId && c.status === 'sold').length;
    return { rows: [{ count }], rowCount: 1 };
  }

  if (upper.includes('FROM TRANSACTIONS T') && upper.includes('JOIN CONTRACTS C') && upper.includes('JOIN LISTINGS L') && upper.includes('WHERE T.LENDER_ID = $1')) {
    const lenderId = params[0];
    const txns = (store.transactions || store.payments || []).filter((t) => t.lender_id === lenderId);
    const rows = txns.map((t) => {
      const c = (store.contracts || []).find((x) => x.id === t.contract_id) || {};
      const l = (store.listings || []).find((x) => x.id === c.listing_id) || {};
      return {
        id: t.id,
        amount: Number(t.amount || 0),
        status: t.status || 'pending',
        due_date: t.due_date || t.created_at,
        paid_at: t.paid_at || null,
        brand: l.brand || 'Device',
        model: l.model || ''
      };
    }).sort((a, b) => new Date(b.due_date) - new Date(a.due_date)).slice(0, 20);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM TRANSACTIONS WHERE STATUS = \'PAID\'')) {
    const txns = (store.transactions || store.payments || []).filter((t) => t.status === 'paid');
    return { rows: txns, rowCount: txns.length };
  }

  if (upper.startsWith('SELECT * FROM TRANSACTIONS WHERE STATUS IN')) {
    const txns = (store.transactions || store.payments || []).filter((t) => ['pending', 'late', 'failed'].includes(t.status));
    return { rows: txns, rowCount: txns.length };
  }

  if (upper.startsWith('SELECT * FROM CONTRACTS WHERE STATUS = \'ACTIVE\'')) {
    const rows = (store.contracts || []).filter((c) => c.status === 'active');
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM PAYOUT_REQUESTS')) {
    const rows = store.payouts || [];
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT BRAND, MODEL, BASE_MONTHLY_RENT FROM LISTINGS')) {
    const rows = (store.listings || []).map((l) => ({
      brand: l.brand,
      model: l.model,
      base_monthly_rent: Number(l.base_monthly_rent || 0),
    }));
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('SELECT COUNT(*)::INT AS COUNT') || upper.includes('SELECT COUNT(*) AS COUNT')) {
    let tableName = 'users';
    if (upper.includes('FROM LISTINGS')) tableName = 'listings';
    else if (upper.includes('FROM CONTRACTS')) tableName = 'contracts';
    else if (upper.includes('FROM DISPUTES')) tableName = 'disputes';
    else if (upper.includes('FROM USERS')) tableName = 'users';

    const items = store[tableName] || [];
    let count = items.length;
    if (upper.includes("STATUS = 'ACTIVE'")) {
      count = items.filter((x) => x.status === 'active').length;
    } else if (upper.includes("KYC_STATUS = 'PENDING'")) {
      count = items.filter((x) => x.kyc_status === 'pending').length;
    } else if (upper.includes("BOX_VERIFICATION_STATUS = 'PENDING'")) {
      count = items.filter((x) => x.box_verification_status === 'pending').length;
    } else if (upper.includes("STATUS = 'OPEN'")) {
      count = items.filter((x) => x.status === 'open').length;
    }
    return { rows: [{ count }], rowCount: 1 };
  }

  if (upper.includes('SELECT COALESCE(SUM(AMOUNT), 0)::NUMERIC AS TOTAL FROM TRANSACTIONS WHERE STATUS = \'PAID\'')) {
    const txns = store.transactions || store.payments || [];
    const total = txns.filter((t) => t.status === 'paid').reduce((s, t) => s + Number(t.amount || 0), 0);
    return { rows: [{ total }], rowCount: 1 };
  }

  if (upper.includes('SELECT COALESCE(SUM(AMOUNT + LATE_FEE), 0)::NUMERIC AS TOTAL FROM TRANSACTIONS WHERE STATUS IN (\'PENDING\',\'LATE\',\'FAILED\')')) {
    const txns = store.transactions || store.payments || [];
    const total = txns.filter((t) => ['pending', 'late', 'failed'].includes(t.status)).reduce((s, t) => s + Number(t.amount || 0) + Number(t.late_fee || 0), 0);
    return { rows: [{ total }], rowCount: 1 };
  }

  if (upper.includes('SELECT COALESCE(SUM(')) {
    return { rows: [{ total: 0 }], rowCount: 1 };
  }

  // LISTINGS: BOX VERIFICATION PENDING OR ALL HISTORY
  if (upper.includes('FROM LISTINGS L') && upper.includes('JOIN USERS U') && upper.includes("BOX_VERIFICATION_STATUS = 'PENDING'")) {
    const pendingListings = (store.listings || [])
      .filter((l) => l.box_verification_status === 'pending')
      .sort((a, b) => new Date(a.updated_at || a.created_at || 0) - new Date(b.updated_at || b.created_at || 0));
    const rows = pendingListings.map((l) => {
      const u = store.users.find((x) => x.id === l.lender_id) || {};
      return {
        ...l,
        invoice_pdf_url: l.invoice_pdf_url || null,
        user_code: u.user_code || ('PR-USR-' + String(u.id || '').toUpperCase().slice(0, 8)),
        parcel_tag: 'PR-PKT-' + String(l.id || '').toUpperCase().slice(0, 8),
        lender_name: u.full_name || 'Lender',
        lender_phone: u.phone || '',
        lender_email: u.email || '',
        upi_id: u.upi_id || null,
        bank_account_no: u.bank_account_no || null,
        delivery_recipient: u.delivery_recipient || null,
        delivery_phone: u.delivery_phone || null,
        delivery_address: u.delivery_address || null,
        delivery_landmark: u.delivery_landmark || null,
        delivery_city: u.delivery_city || null,
        delivery_state: u.delivery_state || null,
        delivery_pincode: u.delivery_pincode || null,
      };
    });
    return { rows, rowCount: rows.length };
  }

  // LISTINGS: SINGLE LISTING WITH LENDER DETAILS
  if (upper.includes('FROM LISTINGS L JOIN USERS U') && upper.includes('WHERE L.ID = $1')) {
    const listingId = params[0];
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (!l) return { rows: [], rowCount: 0 };
    const u = store.users.find((x) => x.id === l.lender_id) || {};
    return {
      rows: [{
        ...l,
        invoice_pdf_url: l.invoice_pdf_url || null,
        user_code: u.user_code || ('PR-USR-' + String(u.id || '').toUpperCase().slice(0, 8)),
        parcel_tag: 'PR-PKT-' + String(l.id || '').toUpperCase().slice(0, 8),
        lender_name: u.full_name || 'Lender',
        lender_phone: u.phone || '',
        lender_email: u.email || '',
        kyc_status: u.kyc_status || 'pending',
        upi_id: u.upi_id || null,
        bank_name: u.bank_name || null,
        bank_account_no: u.bank_account_no || null,
        ifsc_code: u.ifsc_code || null,
        delivery_recipient: u.delivery_recipient || null,
        delivery_phone: u.delivery_phone || null,
        delivery_address: u.delivery_address || null,
        delivery_landmark: u.delivery_landmark || null,
        delivery_city: u.delivery_city || null,
        delivery_state: u.delivery_state || null,
        delivery_pincode: u.delivery_pincode || null,
      }],
      rowCount: 1,
    };
  }

  // LENDER RENT COMMITMENTS (CUSTODY ONLY) OR COMPLETE DEVICE HISTORY (/* INCLUDE_ALL_HISTORY */)
  if (upper.includes('FROM LISTINGS L') && upper.includes('AGREEMENT_SIGNER_NAME') && upper.includes('LEFT JOIN LATERAL')) {
    const includeAllHistory = upper.includes('INCLUDE_ALL_HISTORY');
    const payouts = store.lender_rent_payouts || [];
    const contracts = (store.contracts || []).filter((c) => c.status !== 'terminated');
    const shipments = store.shipments || [];
    const rows = [];
    for (const l of (store.listings || [])) {
      const u = (store.users || []).find((x) => x.id === l.lender_id);
      if (!u) continue;
      if (!includeAllHistory) {
        const isVerifiedAndInCustody =
          l.box_verification_status === 'approved' &&
          ['active', 'rented'].includes(l.status) &&
          l.return_status !== 'delivered';
        if (!isVerifiedAndInCustody) continue;
      }
      const isPlatformUser = Boolean(u.is_admin) || String(u.email || '').toLowerCase() === 'platform@phonerent.app';
      if (isPlatformUser) continue;

      const latestContract = contracts
        .filter((c) => c.listing_id === l.id)
        .sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0))[0] || null;

      const latestShipment = shipments
        .filter((s) =>
          s.listing_id === l.id ||
          (latestContract && s.contract_id === latestContract.id) ||
          (s.created_by === u.id && String(s.delivery_address || '').trim() &&
            (!s.phone_model || String(s.phone_model).toLowerCase().includes(String(l.model || '').toLowerCase())))
        )
        .sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0))[0] || null;

      const fallbackUserShipment = latestShipment || shipments
        .filter((s) => s.created_by === u.id && String(s.delivery_address || '').trim())
        .sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0))[0] || null;

      rows.push({
        listing_id: l.id,
        brand: l.brand,
        model: l.model,
        imei: l.imei,
        serial_number: l.serial_number || null,
        purchase_date: l.purchase_date || null,
        condition_grade: l.condition_grade,
        base_monthly_rent: Number(l.base_monthly_rent || 0),
        rental_months: Number(l.rental_months || 5),
        purchase_price: Number(l.purchase_price || 0),
        storage_gb: l.storage_gb || null,
        battery_health_pct: l.battery_health_pct || null,
        listing_city: l.city || null,
        photos: l.photos || [],
        box_photo_url: l.box_photo_url || null,
        invoice_pdf_url: l.invoice_pdf_url || null,
        box_verification_status: l.box_verification_status || 'unsubmitted',
        box_verified_at: l.box_verified_at || null,
        box_verification_note: l.box_verification_note || null,
        listing_status: l.status,
        listing_created_at: l.created_at,
        agreement_accepted: l.agreement_accepted !== false,
        agreement_accepted_at: l.agreement_accepted_at || l.created_at || null,
        agreement_signer_name: l.agreement_signer_name || u.full_name || 'Lender',
        agreement_version: l.agreement_version || null,
        pickup_recipient: l.pickup_recipient || null,
        pickup_phone: l.pickup_phone || null,
        pickup_address: l.pickup_address || null,
        pickup_landmark: l.pickup_landmark || null,
        pickup_city: l.pickup_city || null,
        pickup_state: l.pickup_state || null,
        pickup_pincode: l.pickup_pincode || null,
        return_status: l.return_status || null,
        return_reason: l.return_reason || null,
        return_recipient: l.return_recipient || null,
        return_phone: l.return_phone || null,
        return_address: l.return_address || null,
        return_landmark: l.return_landmark || null,
        return_city: l.return_city || null,
        return_state: l.return_state || null,
        return_pincode: l.return_pincode || null,
        return_waybill: l.return_waybill || null,
        return_order_id: l.return_order_id || null,
        return_booked_at: l.return_booked_at || null,
        return_address_updated_by_user: Boolean(l.return_address_updated_by_user),
        return_address_updated_at: l.return_address_updated_at || null,
        lender_id: u.id,
        user_code: u.user_code || ('PR-USR-' + String(u.id || '').toUpperCase().slice(0, 8)),
        lender_name: u.full_name || 'Lender',
        lender_email: u.email || '',
        lender_phone: u.phone || '',
        upi_id: u.upi_id || '',
        bank_name: u.bank_name || '',
        bank_account_no: u.bank_account_no || '',
        ifsc_code: u.ifsc_code || '',
        account_holder_name: u.account_holder_name || u.full_name || '',
        kyc_status: u.kyc_status || 'pending',
        kyc_document_no: u.kyc_document_no || null,
        kyc_verified_at: u.kyc_verified_at || null,
        lender_city: u.city || l.city || '',
        lender_area: u.area || '',
        lender_is_admin: Boolean(u.is_admin),
        user_delivery_recipient: u.delivery_recipient || null,
        user_delivery_phone: u.delivery_phone || null,
        user_delivery_address: u.delivery_address || null,
        user_delivery_landmark: u.delivery_landmark || null,
        user_delivery_city: u.delivery_city || null,
        user_delivery_state: u.delivery_state || null,
        user_delivery_pincode: u.delivery_pincode || null,
        contract_id: latestContract?.id || null,
        contract_status: latestContract?.status || null,
        contract_start_date: latestContract?.start_date || null,
        contract_end_date: latestContract?.end_date || null,
        contract_lock_in_end_date: latestContract?.lock_in_end_date || null,
        contract_monthly_rent: latestContract?.monthly_rent != null ? Number(latestContract.monthly_rent) : null,
        contract_delivery_recipient: latestContract?.delivery_recipient || null,
        contract_delivery_phone: latestContract?.delivery_phone || null,
        contract_delivery_address: latestContract?.delivery_address || null,
        contract_delivery_landmark: latestContract?.delivery_landmark || null,
        contract_delivery_city: latestContract?.delivery_city || null,
        contract_delivery_state: latestContract?.delivery_state || null,
        contract_delivery_pincode: latestContract?.delivery_pincode || null,
        contract_delivery_waybill: latestContract?.delivery_waybill || latestContract?.waybill || null,
        contract_delivery_status: latestContract?.delivery_status || null,
        shipment_recipient: fallbackUserShipment?.customer_name || null,
        shipment_phone: fallbackUserShipment?.customer_phone || null,
        shipment_address: fallbackUserShipment?.delivery_address || null,
        shipment_landmark: fallbackUserShipment?.landmark || null,
        shipment_city: fallbackUserShipment?.city || null,
        shipment_state: fallbackUserShipment?.state || null,
        shipment_pincode: fallbackUserShipment?.pincode || null,
        shipment_waybill: fallbackUserShipment?.waybill || fallbackUserShipment?.awb_code || null,
        shipment_status: fallbackUserShipment?.status || null,
        shipment_courier: fallbackUserShipment?.courier || null,
      });
    }
    rows.sort((a, b) => new Date(b.listing_created_at || 0) - new Date(a.listing_created_at || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM LENDER_RENT_PAYOUTS') && upper.includes('INSTALLMENT_NO = $')) {
    const payouts = store.lender_rent_payouts || [];
    const [listingId, contractId, installmentNo] = params;
    const rows = payouts.filter((p) =>
      Number(p.installment_no) === Number(installmentNo) &&
      (p.status || 'paid') === 'paid' &&
      (p.listing_id === listingId || p.contract_id === contractId || p.contract_id === listingId)
    );
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM LENDER_RENT_PAYOUTS')) {
    const rows = [...(store.lender_rent_payouts || [])].sort(
      (a, b) => Number(b.installment_no || 0) - Number(a.installment_no || 0)
    );
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO LENDER_RENT_PAYOUTS')) {
    const [
      id, contract_id, lender_id, listing_id, installment_no, total_months,
      amount, due_date, payment_method, upi_id, utr_number, admin_notes,
    ] = params;
    const now = new Date().toISOString();
    const entry = {
      id: id || ('lrp-' + uuidv4().slice(0, 8)),
      contract_id,
      lender_id,
      listing_id: listing_id || null,
      installment_no: Number(installment_no || 1),
      total_months: Number(total_months || 5),
      amount: Number(amount || 0),
      due_date,
      paid_date: now,
      status: 'paid',
      payment_method: payment_method || 'UPI',
      upi_id: upi_id || '',
      utr_number: utr_number || '',
      admin_notes: admin_notes || null,
      created_at: now,
      updated_at: now,
    };
    store.lender_rent_payouts = store.lender_rent_payouts || [];
    store.lender_rent_payouts.unshift(entry);
    saveStore(store);
    return { rows: [entry], rowCount: 1 };
  }

  // LISTINGS: ALL LISTINGS FOR ADMIN
  if (upper.includes('FROM LISTINGS L') && upper.includes('JOIN USERS U') && upper.includes('LEFT JOIN CONTRACTS C')) {
    const rows = (store.listings || []).map((l) => {
      const u = store.users.find((x) => x.id === l.lender_id) || {};
      const activeContract = (store.contracts || []).find((c) => c.listing_id === l.id && c.status === 'active');
      const activeRenter = activeContract ? store.users.find((x) => x.id === activeContract.renter_id) : null;
      return {
        ...l,
        parcel_tag: 'PR-PKT-' + String(l.id || '').toUpperCase().slice(0, 8),
        lender_user_code: 'PR-USR-' + String(u.id || '').toUpperCase().slice(0, 8),
        lender_name: u.full_name || 'Lender',
        lender_phone: u.phone || '',
        lender_email: u.email || '',
        upi_id: u.upi_id || null,
        bank_account_no: u.bank_account_no || null,
        active_contract_id: activeContract?.id || null,
        active_contract_status: activeContract?.status || null,
        active_renter_name: activeRenter?.full_name || null,
      };
    }).sort((a, b) => new Date(b.created_at) - new Date(a.created_at));
    return { rows, rowCount: rows.length };
  }

  // UPDATE LISTINGS: PROOF UPLOAD (BOX PHOTO / INVOICE PDF)
  if (upper.startsWith('UPDATE LISTINGS') && (upper.includes('BOX_PHOTO_URL = COALESCE') || upper.includes('INVOICE_PDF_URL = COALESCE'))) {
    const now = new Date().toISOString();
    if (upper.includes('INVOICE_PDF_URL = COALESCE($1, INVOICE_PDF_URL)') && upper.includes('BOX_PHOTO_URL = COALESCE($2, BOX_PHOTO_URL)') && upper.includes('WHERE ID = $4')) {
      const [invoiceUrl, boxUrl, nextBoxStatus, listingId] = params;
      const l = (store.listings || []).find((x) => x.id === listingId);
      if (!l) return { rows: [], rowCount: 0 };
      if (invoiceUrl) l.invoice_pdf_url = invoiceUrl;
      if (boxUrl) l.box_photo_url = boxUrl;
      l.box_verification_status = nextBoxStatus || 'pending';
      if (l.box_verification_status === 'pending') l.status = 'pending_box_verification';
      l.updated_at = now;
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    const [url1, url2, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (!l) return { rows: [], rowCount: 0 };
    if (upper.includes('SET INVOICE_PDF_URL = COALESCE($1')) {
      if (url1) l.invoice_pdf_url = url1;
      if (url2) l.box_photo_url = url2;
    } else {
      if (url1) l.box_photo_url = url1;
      if (url2) l.invoice_pdf_url = url2;
    }
    l.box_verification_status = 'pending';
    l.status = 'pending_box_verification';
    l.updated_at = now;
    saveStore(store);
    return { rows: [l], rowCount: 1 };
  }

  // UPDATE LISTINGS: BOX VERIFICATION
  if (upper.startsWith('UPDATE LISTINGS SET BOX_VERIFICATION_STATUS = $1')) {
    const [boxStatus, listingStatus, note, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      l.box_verification_status = boxStatus;
      l.status = listingStatus;
      l.box_verification_note = note || null;
      l.box_verified_at = boxStatus === 'approved' ? new Date().toISOString() : null;
      l.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // UPDATE LISTINGS: FAULTY RETURN (COD) & TENURE RETURN BOOKING DETAILS
  if (upper.startsWith('UPDATE LISTINGS SET RETURN_STATUS = $1, RETURN_REASON = $2')) {
    const [
      return_status, return_reason, return_recipient, return_phone, return_address,
      return_landmark, return_city, return_state, return_pincode, return_cod_amount,
      return_cod_status, return_waybill, return_order_id, booked, listingId
    ] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      l.return_status = return_status || null;
      l.return_reason = return_reason || null;
      l.return_recipient = return_recipient || null;
      l.return_phone = return_phone || null;
      l.return_address = return_address || null;
      l.return_landmark = return_landmark || null;
      l.return_city = return_city || null;
      l.return_state = return_state || null;
      l.return_pincode = return_pincode || null;
      l.return_cod_amount = return_cod_amount == null ? null : Number(return_cod_amount);
      l.return_cod_status = return_cod_status || null;
      l.return_waybill = return_waybill || null;
      l.return_order_id = return_order_id || null;
      if (booked && !l.return_booked_at) l.return_booked_at = new Date().toISOString();
      l.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // UPDATE LISTINGS: ORIGIN PICKUP ADDRESS OR TENURE RETURN MARK DELIVERED
  if (upper.startsWith('UPDATE LISTINGS SET PICKUP_RECIPIENT = $1')) {
    const [recipient, phone, address, landmark, city, state, pincode, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      l.pickup_recipient = recipient || null;
      l.pickup_phone = phone || null;
      l.pickup_address = address || null;
      l.pickup_landmark = landmark || null;
      l.pickup_city = city || null;
      l.pickup_state = state || null;
      l.pickup_pincode = pincode || null;
      l.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('UPDATE LISTINGS SET RETURN_RECIPIENT = $1, RETURN_PHONE = $2')) {
    const [recipient, phone, address, landmark, city, state, pincode, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      const now = new Date().toISOString();
      l.return_recipient = recipient || null;
      l.return_phone = phone || null;
      l.return_address = address || null;
      l.return_landmark = landmark || null;
      l.return_city = city || null;
      l.return_state = state || null;
      l.return_pincode = pincode || null;
      l.return_address_updated_by_user = true;
      l.return_address_updated_at = now;
      l.updated_at = now;
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('UPDATE LISTINGS SET RETURN_STATUS = $1, STATUS = $2')) {
    const [returnStatus, listingStatus, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      l.return_status = returnStatus || null;
      l.status = listingStatus || l.status;
      l.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // UPDATE LISTINGS: COD COLLECTED
  if (upper.startsWith('UPDATE LISTINGS SET RETURN_COD_STATUS = $1')) {
    const [returnCodStatus, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      l.return_cod_status = returnCodStatus;
      l.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // UPDATE LISTINGS: STATUS / MODERATE
  if (upper.startsWith('UPDATE LISTINGS SET STATUS = $1')) {
    const [status, listingId] = params;
    const l = (store.listings || []).find((x) => x.id === listingId);
    if (l) {
      l.status = status;
      l.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [l], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // CONTRACTS / RENTALS LIST
  if (upper.includes('FROM CONTRACTS C') && upper.includes('JOIN LISTINGS L')) {
    const txns = store.transactions || store.payments || [];
    let contractsList = store.contracts || [];
    if (upper.includes('WHERE C.LENDER_ID = $1 OR C.RENTER_ID = $1') || upper.includes('WHERE (C.LENDER_ID = $1 OR C.RENTER_ID = $1)')) {
      const uid = params[0];
      contractsList = contractsList.filter((c) => c.lender_id === uid || c.renter_id === uid);
      if (upper.includes('C.STATUS = $2') && params[1]) {
        contractsList = contractsList.filter((c) => c.status === params[1]);
      }
    } else if (upper.includes('WHERE C.LENDER_ID = $1')) {
      const uid = params[0];
      contractsList = contractsList.filter((c) => c.lender_id === uid);
    } else if (upper.includes('WHERE C.RENTER_ID = $1')) {
      const uid = params[0];
      contractsList = contractsList.filter((c) => c.renter_id === uid);
    } else if (upper.includes('WHERE C.ID = $1')) {
      const cid = params[0];
      contractsList = contractsList.filter((c) => c.id === cid);
    }

    const rows = contractsList.map((c) => {
      const l = (store.listings || []).find((x) => x.id === c.listing_id) || {};
      const lu = store.users.find((x) => x.id === c.lender_id) || {};
      const ru = store.users.find((x) => x.id === c.renter_id) || {};
      const contractTxns = txns.filter((t) => t.contract_id === c.id);
      const paidTxns = contractTxns.filter((t) => t.status === 'paid');
      const dueTxns = contractTxns.filter((t) => ['pending', 'late', 'failed'].includes(t.status));
      const amount_paid = paidTxns.reduce((s, t) => s + Number(t.amount || 0) + Number(t.late_fee || 0), 0);
      const amount_due = dueTxns.reduce((s, t) => s + Number(t.amount || 0) + Number(t.late_fee || 0), 0);

      const start = new Date(c.start_date || c.created_at);
      const end = c.end_date ? new Date(c.end_date) : new Date();
      const months_given = Math.max(1, (end.getFullYear() - start.getFullYear()) * 12 + (end.getMonth() - start.getMonth()) + 1);
      const shipment = (store.shipments || []).find(
        (s) => s.contract_id === c.id || (c.delivery_waybill && (s.waybill === c.delivery_waybill || s.awb_code === c.delivery_waybill))
      ) || null;

      return {
        ...c,
        contract_id: c.id,
        waybill: c.delivery_waybill || c.waybill || shipment?.waybill || null,
        shipment_status: shipment?.status || null,
        courier: shipment?.courier || null,
        assigned_at: shipment?.pickup_scheduled_date || c.delivery_booked_at || null,
        monthly_rent: Number(c.monthly_rent || 0),
        total_paid: Number(c.total_paid || 0),
        buyout_price: c.buyout_price ? Number(c.buyout_price) : null,
        brand: l.brand || 'Device',
        model: l.model || '',
        imei: l.imei || '',
        parcel_tag: 'PR-PKT-' + String(l.id || '').toUpperCase().slice(0, 8),
        lender_id: lu.id,
        lender_name: lu.full_name || 'Lender',
        lender_phone: lu.phone || '',
        lender_email: lu.email || '',
        lender_upi: lu.upi_id || null,
        renter_id: ru.id,
        renter_upi: ru.upi_id || null,
        renter_name: ru.full_name || 'Renter',
        renter_phone: ru.phone || '',
        renter_email: ru.email || '',
        lender_user_code: 'PR-USR-' + String(lu.id || '').toUpperCase().slice(0, 8),
        renter_user_code: 'PR-USR-' + String(ru.id || '').toUpperCase().slice(0, 8),
        months_given,
        amount_paid,
        amount_due,
        paid_installments: paidTxns.length,
        due_installments: dueTxns.length,
      };
    }).sort((a, b) => new Date(b.created_at) - new Date(a.created_at));
    return { rows, rowCount: rows.length };
  }

  // PAYMENTS / TRANSACTIONS LIST
  if (upper.includes('FROM TRANSACTIONS T') && upper.includes('JOIN CONTRACTS C')) {
    const txns = store.transactions || store.payments || [];
    let filtered = txns;
    if (upper.includes('WHERE T.RENTER_ID = $1 OR T.LENDER_ID = $1') || upper.includes('WHERE (T.RENTER_ID = $1 OR T.LENDER_ID = $1)')) {
      const uid = params[0];
      filtered = txns.filter((t) => t.renter_id === uid || t.lender_id === uid);
    } else if (upper.includes('WHERE T.LENDER_ID = $1')) {
      const uid = params[0];
      filtered = txns.filter((t) => t.lender_id === uid);
    } else if (upper.includes('WHERE T.RENTER_ID = $1')) {
      const uid = params[0];
      filtered = txns.filter((t) => t.renter_id === uid);
    } else if (upper.includes('WHERE T.GATEWAY_ORDER_ID = $1')) {
      const oid = params[0];
      filtered = txns.filter((t) => t.gateway_order_id === oid);
    } else if (upper.includes('WHERE T.STATUS = $1') || upper.includes('WHERE STATUS = $1')) {
      filtered = txns.filter((t) => t.status === params[0]);
    }

    const rows = filtered.map((t) => {
      const c = (store.contracts || []).find((x) => x.id === t.contract_id) || {};
      const l = (store.listings || []).find((x) => x.id === c.listing_id) || {};
      const lu = store.users.find((x) => x.id === t.lender_id || x.id === c.lender_id) || {};
      const ru = store.users.find((x) => x.id === t.renter_id || x.id === c.renter_id) || {};
      return {
        ...t,
        amount: Number(t.amount || 0),
        late_fee: Number(t.late_fee || 0),
        monthly_rent: Number(c.monthly_rent || t.amount || 0),
        start_date: c.start_date || null,
        lock_in_end_date: c.lock_in_end_date || null,
        contract_status: c.status || 'active',
        brand: l.brand || 'Device',
        model: l.model || '',
        renter_user_code: 'PR-USR-' + String(ru.id || '').toUpperCase().slice(0, 8),
        lender_user_code: 'PR-USR-' + String(lu.id || '').toUpperCase().slice(0, 8),
        lender_name: lu.full_name || 'Lender',
        lender_phone: lu.phone || '',
        lender_upi: lu.upi_id || null,
        lender_bank: lu.bank_account_no || null,
        renter_name: ru.full_name || 'Renter',
        renter_phone: ru.phone || '',
        renter_email: ru.email || '',
      };
    }).sort((a, b) => new Date(b.due_date || b.created_at) - new Date(a.due_date || a.created_at));
    return { rows, rowCount: rows.length };
  }

  // PAYOUTS LIST
  if (upper.includes('FROM PAYOUT_REQUESTS P') && upper.includes('JOIN USERS U')) {
    const payouts = store.payouts || [];
    const rows = payouts.map((p) => {
      const u = store.users.find((x) => x.id === p.lender_id) || {};
      return {
        ...p,
        lender_name: u.full_name || 'Lender',
        lender_email: u.email || '',
        lender_phone: u.phone || '',
        upi_id: u.upi_id || null,
        bank_account_no: u.bank_account_no || null,
        ifsc_code: u.ifsc_code || null,
        account_holder_name: u.account_holder_name || u.full_name || null,
        lender_user_code: 'PR-USR-' + String(u.id || '').toUpperCase().slice(0, 8),
      };
    }).sort((a, b) => new Date(b.created_at) - new Date(a.created_at));
    return { rows, rowCount: rows.length };
  }

  // PROCESS PAYOUT
  if (upper.startsWith('UPDATE PAYOUT_REQUESTS SET STATUS = $1')) {
    const [status, gatewayRef, payoutId] = params;
    const p = (store.payouts || []).find((x) => x.id === payoutId);
    if (p) {
      p.status = status;
      p.gateway_ref = gatewayRef;
      p.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [p], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // DISPUTES LIST
  if (upper.includes('FROM DISPUTES D')) {
    const disputes = store.disputes || [];
    const rows = disputes.map((d) => {
      const c = (store.contracts || []).find((x) => x.id === d.contract_id) || {};
      const l = (store.listings || []).find((x) => x.id === c.listing_id) || {};
      const uRaised = store.users.find((x) => x.id === d.raised_by) || {};
      const uAgainst = store.users.find((x) => x.id === d.against_id) || {};
      return {
        ...d,
        monthly_rent: c.monthly_rent || 0,
        contract_status: c.status || 'active',
        start_date: c.start_date || null,
        lock_in_end_date: c.lock_in_end_date || null,
        phone_brand: l.brand || 'Device',
        phone_model: l.model || '',
        imei: l.imei || '',
        parcel_tag: 'PR-PKT-' + String(l.id || '').toUpperCase().slice(0, 8),
        raised_by_name: uRaised.full_name || 'Complainant',
        raised_by_email: uRaised.email || '',
        raised_by_phone: uRaised.phone || '',
        raised_by_user_code: 'PR-USR-' + String(uRaised.id || '').toUpperCase().slice(0, 8),
        against_name: uAgainst.full_name || 'Respondent',
        against_email: uAgainst.email || '',
        against_phone: uAgainst.phone || '',
        against_user_code: 'PR-USR-' + String(uAgainst.id || '').toUpperCase().slice(0, 8),
      };
    }).sort((a, b) => new Date(b.created_at) - new Date(a.created_at));
    return { rows, rowCount: rows.length };
  }

  // RESOLVE DISPUTE
  if (upper.startsWith('UPDATE DISPUTES SET STATUS = $1')) {
    const [status, resolution, resolvedBy, disputeId] = params;
    const d = (store.disputes || []).find((x) => x.id === disputeId);
    if (d) {
      d.status = status;
      d.resolution = resolution;
      d.resolved_by = resolvedBy;
      d.resolved_at = new Date().toISOString();
      saveStore(store);
      return { rows: [d], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // PHONES / PHONE MODELS CATALOG
  if (upper.startsWith('DELETE FROM PHONES') || upper.startsWith('DELETE FROM PHONE_MODELS')) {
    const id = params[0];
    store.phone_models = (store.phone_models || []).filter((p) => p.id !== id);
    saveStore(store);
    return { rows: [], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE PHONES') || upper.startsWith('UPDATE PHONE_MODELS')) {
    const id = params[params.length - 1];
    store.phone_models = store.phone_models || [];
    const idx = store.phone_models.findIndex((p) => p.id === id);
    if (idx !== -1) {
      const p = store.phone_models[idx];
      if (params[0] !== null && params[0] !== undefined) p.brand = params[0];
      if (params[1] !== null && params[1] !== undefined) p.model = params[1];
      if (params[2] !== null && params[2] !== undefined) p.displayName = params[2];
      if (params[3]) {
        try {
          const parsed = typeof params[3] === 'string' ? JSON.parse(params[3]) : params[3];
          p.specs = parsed;
          if (parsed.category) p.category = parsed.category;
          if (parsed.basePricePerDay) p.basePricePerDay = Number(parsed.basePricePerDay);
          if (parsed.baseMonthlyRent) p.baseMonthlyRent = Number(parsed.baseMonthlyRent);
          if (parsed.securityDeposit) p.securityDeposit = Number(parsed.securityDeposit);
          if (parsed.ramOptions) p.ramOptions = parsed.ramOptions;
          if (parsed.storageOptions) p.storageOptions = parsed.storageOptions;
          if (parsed.colorOptions) p.colorOptions = parsed.colorOptions;
          if (parsed.images) p.images = parsed.images;
          if (parsed.imageUrl) p.imageUrl = parsed.imageUrl;
          if (parsed.description !== undefined) p.description = parsed.description;
        } catch (e) { }
      }
      if (params[4] !== null && params[4] !== undefined) {
        p.imageUrl = params[4];
        p.images = [params[4]];
      }
      if (params[5] !== null && params[5] !== undefined) p.isActive = Boolean(params[5]);
      p.updatedAt = new Date().toISOString();
      saveStore(store);
      return { rows: [p], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.includes('FROM PHONES') || upper.includes('FROM PHONE_MODELS')) {
    let models = (store.phone_models || []).sort((a, b) => new Date(b.createdAt || b.created_at || 0) - new Date(a.createdAt || a.created_at || 0));
    // Apply is_active filter if present in query
    if (/is_active\s*=\s*true/i.test(text) || /is_active\s*=\s*\$?\d+/i.test(text)) {
      models = models.filter(m => m.isActive !== false && m.is_active !== false);
    }
    return { rows: models, rowCount: models.length };
  }

  if (upper.startsWith('INSERT INTO PHONES') || upper.startsWith('INSERT INTO PHONE_MODELS')) {
    // New format: (brand, model, display_name, specs, image_url, is_active)
    let specsObj = {};
    const specsParam = params[3];
    if (specsParam) {
      try { specsObj = typeof specsParam === 'string' ? JSON.parse(specsParam) : specsParam; } catch (e) { }
    }
    const daily = Number(specsObj.basePricePerDay || 100);
    const imgArr = Array.isArray(specsObj.images) ? specsObj.images : (params[4] ? [params[4]] : []);
    const phone = {
      id: uuidv4(),
      brand: params[0] || 'Apple',
      model: params[1] || 'iPhone 15',
      displayName: params[2] || `${params[0] || ''} ${params[1] || ''}`.trim(),
      category: specsObj.category || 'Flagship',
      basePricePerDay: daily,
      baseMonthlyRent: specsObj.baseMonthlyRent || (daily * 30),
      securityDeposit: specsObj.securityDeposit || (daily * 60),
      images: imgArr,
      imageUrl: imgArr[0] || params[4] || '/images/phones/phone_apple.png',
      isActive: params[5] !== undefined ? Boolean(params[5]) : true,
      description: specsObj.description || null,
      specs: specsObj,
      ramOptions: specsObj.ramOptions || ['8 GB'],
      storageOptions: specsObj.storageOptions || ['128 GB', '256 GB'],
      colorOptions: specsObj.colorOptions || ['Default Color'],
      createdAt: new Date().toISOString(),
      updatedAt: new Date().toISOString(),
    };
    store.phone_models = store.phone_models || [];
    store.phone_models.push(phone);
    saveStore(store);
    return { rows: [phone], rowCount: 1 };
  }

  // USER COMPLAINTS & GRIEVANCES
  if (upper.includes('FROM COMPLAINTS WHERE USER_ID = $1')) {
    const userId = params[0];
    const rows = (store.complaints || []).filter((c) => c.user_id === userId).sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM COMPLAINTS WHERE ID = $1')) {
    const complaintId = params[0];
    const row = (store.complaints || []).find((c) => c.id === complaintId);
    return { rows: row ? [row] : [], rowCount: row ? 1 : 0 };
  }

  if (upper.includes('FROM COMPLAINTS')) {
    const rows = (store.complaints || []).sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO COMPLAINTS')) {
    const complaint = {
      id: params[0] || ('cmp-' + Math.floor(10000 + Math.random() * 90000)),
      user_id: params[1] || null,
      user_name: params[2] || 'Customer',
      user_email: params[3] || null,
      subject: params[4] || 'Complaint',
      category: params[5] || 'general',
      description: params[6] || '',
      priority: params[7] || 'medium',
      status: 'submitted',
      admin_reply: null,
      image_url: params[8] || null,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };
    store.complaints = store.complaints || [];
    store.complaints.unshift(complaint);
    saveStore(store);
    return { rows: [complaint], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE COMPLAINTS')) {
    const complaintId = params[params.length - 1];
    store.complaints = store.complaints || [];
    const idx = store.complaints.findIndex((c) => c.id === complaintId);
    if (idx !== -1) {
      const c = store.complaints[idx];
      if (params[0] !== undefined && params[0] !== null && params[0] !== '') c.status = params[0];
      if (params[1] !== undefined) c.admin_reply = params[1];
      c.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [c], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // FAQS & KNOWLEDGE BASE
  if (upper.includes('FROM FAQS WHERE ID = $1')) {
    const faqId = params[0];
    const item = (store.faqs || []).find((f) => f.id === faqId);
    return { rows: item ? [item] : [], rowCount: item ? 1 : 0 };
  }

  if (upper.includes('FROM FAQS WHERE IS_ACTIVE = TRUE') || upper.includes('FROM FAQS WHERE IS_ACTIVE = $1')) {
    const rows = (store.faqs || [])
      .filter((f) => f.is_active !== false)
      .sort((a, b) => (a.sort_order || 0) - (b.sort_order || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('COUNT(*) AS COUNT FROM FAQS')) {
    return { rows: [{ count: (store.faqs || []).length }], rowCount: 1 };
  }

  if (upper.includes('FROM FAQS')) {
    const rows = (store.faqs || []).sort((a, b) => (a.sort_order || 0) - (b.sort_order || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO FAQS')) {
    const item = {
      id: params[0] || ('faq-' + Math.floor(1000 + Math.random() * 9000)),
      question: params[1] || '',
      answer: params[2] || '',
      category: params[3] || 'General',
      sort_order: Number(params[4] || 0),
      is_active: params[5] !== false,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };
    store.faqs = store.faqs || [];
    const existingIdx = store.faqs.findIndex((f) => f.id === item.id);
    if (existingIdx !== -1) {
      store.faqs[existingIdx] = { ...store.faqs[existingIdx], ...item };
    } else {
      store.faqs.push(item);
    }
    saveStore(store);
    return { rows: [item], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE FAQS')) {
    const faqId = params[params.length - 1];
    store.faqs = store.faqs || [];
    const idx = store.faqs.findIndex((f) => f.id === faqId);
    if (idx !== -1) {
      const f = store.faqs[idx];
      if (params[0] !== undefined) f.question = params[0];
      if (params[1] !== undefined) f.answer = params[1];
      if (params[2] !== undefined) f.category = params[2];
      if (params[3] !== undefined) f.sort_order = Number(params[3]);
      if (params[4] !== undefined) f.is_active = Boolean(params[4]);
      f.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [f], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('DELETE FROM FAQS')) {
    const faqId = params[0];
    store.faqs = (store.faqs || []).filter((f) => f.id !== faqId);
    saveStore(store);
    return { rows: [], rowCount: 1 };
  }

  // CUSTOMER SUPPORT TICKETS & MESSAGES
  if (upper.includes('FROM SUPPORT_TICKETS WHERE ID = $1')) {
    const ticketId = params[0];
    const ticket = (store.support_tickets || []).find((t) => t.id === ticketId);
    return { rows: ticket ? [ticket] : [], rowCount: ticket ? 1 : 0 };
  }

  if (upper.includes('FROM SUPPORT_TICKETS WHERE USER_ID = $1')) {
    const userId = params[0];
    const rows = (store.support_tickets || []).filter((t) => t.user_id === userId).sort((a, b) => new Date(b.updated_at || b.created_at) - new Date(a.updated_at || a.created_at));
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM SUPPORT_TICKETS')) {
    const rows = (store.support_tickets || []).sort((a, b) => new Date(b.updated_at || b.created_at) - new Date(a.updated_at || a.created_at));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO SUPPORT_TICKETS')) {
    const ticket = {
      id: params[0] || ('tkt-' + Math.floor(1000 + Math.random() * 9000)),
      user_id: params[1] || null,
      user_name: params[2] || 'Customer',
      user_email: params[3] || null,
      user_phone: params[4] || null,
      subject: params[5] || 'General Inquiry',
      category: params[6] || 'general',
      priority: params[7] || 'medium',
      status: params[8] || 'open',
      escalated: params[9] !== undefined ? Boolean(params[9]) : true,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };
    store.support_tickets = store.support_tickets || [];
    store.support_tickets.unshift(ticket);
    saveStore(store);
    return { rows: [ticket], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE SUPPORT_TICKETS')) {
    const ticketId = params[params.length - 1];
    store.support_tickets = store.support_tickets || [];
    const idx = store.support_tickets.findIndex((t) => t.id === ticketId);
    if (idx !== -1) {
      const t = store.support_tickets[idx];
      if (params[0] !== undefined) t.status = params[0];
      if (params[1] !== undefined) t.priority = params[1];
      t.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [t], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.includes('FROM SUPPORT_MESSAGES WHERE TICKET_ID = $1')) {
    const ticketId = params[0];
    const msgs = (store.support_messages || []).filter((m) => m.ticket_id === ticketId).sort((a, b) => new Date(a.created_at) - new Date(b.created_at));
    return { rows: msgs, rowCount: msgs.length };
  }

  if (upper.startsWith('INSERT INTO SUPPORT_MESSAGES')) {
    const hasExplicitId = upper.includes('(ID,') || params.length >= 5;
    const idVal = hasExplicitId ? params[0] : uuidv4();
    const ticketIdVal = hasExplicitId ? params[1] : params[0];
    const roleVal = hasExplicitId ? (params[2] || 'user') : (params[1] || 'user');
    const nameVal = hasExplicitId ? (params[3] || 'Customer') : (params[2] || 'Customer');
    const msgVal = hasExplicitId ? (params[4] || '') : (params[3] || '');
    const createdAtVal = (hasExplicitId && params[5]) ? params[5] : new Date().toISOString();

    const msg = {
      id: idVal || uuidv4(),
      ticket_id: ticketIdVal,
      sender_role: roleVal,
      sender_name: nameVal,
      message: msgVal,
      created_at: createdAtVal,
    };
    store.support_messages = store.support_messages || [];
    store.support_messages.push(msg);
    // Touch parent ticket updated_at
    const parentTicket = (store.support_tickets || []).find((t) => t.id === ticketIdVal);
    if (parentTicket) {
      parentTicket.updated_at = new Date().toISOString();
      if (msg.sender_role === 'admin' && parentTicket.status === 'open') {
        parentTicket.status = 'in_progress';
      }
    }
    saveStore(store);
    return { rows: [msg], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE USERS SET IS_ADMIN')) {
    if (upper.includes('ADMIN_ROLE') && upper.includes('ADMIN_PERMISSIONS')) {
      const [isAdmin, role, permissions, userId] = params;
      store.users = store.users || [];
      const u = store.users.find((x) => x.id === userId);
      if (u) {
        u.is_admin = Boolean(isAdmin);
        u.admin_role = role || (u.is_admin ? 'operations_admin' : null);
        let parsedPerms = permissions;
        if (typeof parsedPerms === 'string') {
          try { parsedPerms = JSON.parse(parsedPerms); } catch { parsedPerms = []; }
        }
        u.admin_permissions = Array.isArray(parsedPerms) ? parsedPerms : [];
        u.updated_at = new Date().toISOString();
        saveStore(store);
        return { rows: [u], rowCount: 1 };
      }
      return { rows: [], rowCount: 0 };
    }
    const [isAdmin, userId] = params;
    store.users = store.users || [];
    const u = store.users.find((x) => x.id === userId);
    if (u) {
      u.is_admin = Boolean(isAdmin);
      u.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [u], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // LISTINGS QUERIES
  if (upper.includes('FROM LISTINGS WHERE ID = $1')) {
    const rows = (store.listings || []).filter((l) => l.id === params[0]);
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM LISTINGS WHERE')) {
    const status = params[0] || 'active';
    const rows = (store.listings || []).filter((l) => l.status === status);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO LISTINGS')) {
    const colsMatch = sql.match(/INSERT\s+INTO\s+listings\s*\(([\s\S]+?)\)\s*VALUES\s*\(([\s\S]+?)\)/i);
    const record = {};
    if (colsMatch) {
      const cols = colsMatch[1].split(',').map((c) => c.trim().toLowerCase()).filter(Boolean);
      const valTokens = colsMatch[2].split(',').map((v) => v.trim());
      cols.forEach((col, i) => {
        const tok = valTokens[i];
        if (!tok) return;
        const pMatch = tok.match(/^\$(\d+)$/);
        if (pMatch) {
          record[col] = params[Number(pMatch[1]) - 1];
        } else if (/^TRUE$/i.test(tok)) {
          record[col] = true;
        } else if (/^FALSE$/i.test(tok)) {
          record[col] = false;
        } else if (/^NOW\(\)$/i.test(tok)) {
          record[col] = new Date().toISOString();
        } else {
          const strMatch = tok.match(/^'(.*)'$/);
          record[col] = strMatch ? strMatch[1] : tok;
        }
      });
    }
    const now = new Date().toISOString();
    const listing = {
      id: record.id || uuidv4(),
      lender_id: record.lender_id ?? params[0],
      phone_model_id: record.phone_model_id ?? null,
      is_manual_entry: Boolean(record.is_manual_entry),
      manual_brand: record.manual_brand ?? null,
      manual_model: record.manual_model ?? null,
      manual_specs: record.manual_specs || {},
      brand: record.brand || 'Apple',
      model: record.model || 'iPhone 15 Pro',
      imei: record.imei || '000000000000000',
      serial_number: record.serial_number || null,
      purchase_date: record.purchase_date || '2024-01-01',
      purchase_price: Number(record.purchase_price || 100000),
      condition_grade: record.condition_grade || 'excellent',
      base_monthly_rent: Number(record.base_monthly_rent || 3000),
      rental_months: Number(record.rental_months || 5),
      buyout_price: record.buyout_price != null ? Number(record.buyout_price) : 45000,
      photos: record.photos || [],
      storage_gb: record.storage_gb || null,
      battery_health_pct: record.battery_health_pct || null,
      latitude: record.latitude ?? null,
      longitude: record.longitude ?? null,
      city: record.city || null,
      box_photo_url: record.box_photo_url || null,
      invoice_pdf_url: record.invoice_pdf_url || null,
      box_verification_status: record.box_verification_status || 'unsubmitted',
      status: record.status || 'pending_box_verification',
      agreement_accepted: record.agreement_accepted !== undefined ? Boolean(record.agreement_accepted) : true,
      agreement_accepted_at: record.agreement_accepted_at || now,
      agreement_signer_name: record.agreement_signer_name || null,
      agreement_version: record.agreement_version || null,
      pickup_recipient: record.pickup_recipient || null,
      pickup_phone: record.pickup_phone || null,
      pickup_address: record.pickup_address || null,
      pickup_landmark: record.pickup_landmark || null,
      pickup_city: record.pickup_city || null,
      pickup_state: record.pickup_state || null,
      pickup_pincode: record.pickup_pincode || null,
      created_at: now,
      updated_at: now,
    };
    store.listings = store.listings || [];
    store.listings.push(listing);
    const u = (store.users || []).find((x) => x.id === listing.lender_id) || {};
    store.notifications = store.notifications || [];
    store.notifications.unshift({
      id: 'notif-' + Date.now().toString(36) + Math.floor(Math.random() * 1000),
      user_id: 'admin',
      title: 'New Order Placed',
      body: `one user placed their order: ${u.full_name || 'Customer'} requested lease for ${listing.brand} ${listing.model}`,
      type: 'order',
      created_at: new Date().toISOString()
    });
    saveStore(store);
    return { rows: [listing], rowCount: 1 };
  }

  if (upper.startsWith('INSERT INTO PAYOUT_REQUESTS')) {
    const [lender_id, amount, thirdArg, fourthArg] = params;
    const resolvedStatus = thirdArg !== undefined && !(upper.includes("'APPROVED'") && params.length === 2)
      ? thirdArg
      : (upper.includes("'APPROVED'") ? 'approved' : 'pending');
    const payout = {
      id: uuidv4(),
      lender_id,
      amount: Number(amount || 0),
      status: resolvedStatus || 'pending',
      gateway_ref: fourthArg || null,
      created_at: new Date().toISOString(),
    };
    store.payouts = store.payouts || [];
    store.payouts.push(payout);
    saveStore(store);
    return { rows: [payout], rowCount: 1 };
  }

  if (upper.startsWith('INSERT INTO TRANSACTIONS')) {
    const newTx = {
      id: uuidv4(),
      contract_id: params[0] || null,
      renter_id: params[1] || null,
      lender_id: params[2] || null,
      amount: Number(params[3] || 0),
      due_date: new Date().toISOString().slice(0, 10),
      status: params[4] || 'pending',
      gateway: params[5] || 'cashfree',
      gateway_order_id: params[6] || null,
      idempotency_key: params[7] || null,
      created_at: new Date().toISOString(),
    };
    store.transactions = store.transactions || store.payments || [];
    store.transactions.push(newTx);
    saveStore(store);
    return { rows: [newTx], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE TRANSACTIONS')) {
    store.transactions = store.transactions || store.payments || [];
    if (upper.includes("SET STATUS = 'PAID'") || upper.includes('SET STATUS = $1')) {
      const tx = store.transactions.find((t) =>
        params.includes(t.id) ||
        (t.gateway_order_id && params.includes(t.gateway_order_id)) ||
        (t.contract_id && params.includes(t.contract_id))
      ) || store.transactions[0];
      if (tx) {
        tx.status = 'paid';
        tx.paid_at = new Date().toISOString();
        if (params[0]) tx.gateway_payment_id = params[0];
        saveStore(store);
        return { rows: [tx], rowCount: 1 };
      }
    }
    return { rows: [], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE CONTRACTS SET TOTAL_PAID')) {
    const [amt, contractId] = params;
    const c = (store.contracts || []).find((x) => x.id === contractId);
    if (c) {
      c.total_paid = (Number(c.total_paid) || 0) + Number(amt || 0);
      saveStore(store);
      return { rows: [c], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // RENTAL REQUEST: contract creation (lease + doorstep delivery request)
  if (upper.startsWith('INSERT INTO CONTRACTS')) {
    const [
      listing_id, lender_id, renter_id, start_date, lock_in_end_date, monthly_rent, buyout_price,
      insurance_covered, insurance_premium,
      delivery_recipient, delivery_phone, delivery_address, delivery_landmark,
      delivery_city, delivery_state,       delivery_pincode, delivery_status, delivery_direction
    ] = params;
    const contract = {
      id: uuidv4(),
      listing_id,
      lender_id,
      renter_id,
      start_date,
      lock_in_end_date,
      end_date: null,
      monthly_rent: Number(monthly_rent || 0),
      buyout_price: buyout_price == null ? null : Number(buyout_price),
      total_paid: 0,
      status: 'pending',
      handoff_token: null,
      checked_out_at: null,
      checked_in_at: null,
      insurance_covered: Boolean(insurance_covered),
      insurance_premium: Number(insurance_premium || 0),
      return_condition_grade: null,
      return_notes: null,
      waybill: null,
      delivery_recipient: delivery_recipient || null,
      delivery_phone: delivery_phone || null,
      delivery_address: delivery_address || null,
      delivery_landmark: delivery_landmark || null,
      delivery_city: delivery_city || null,
      delivery_state: delivery_state || null,
      delivery_pincode: delivery_pincode || null,
      delivery_status: delivery_status || 'not_requested',
      delivery_direction: delivery_direction || null,
      delivery_waybill: null,
      delivery_order_id: null,
      delivery_cancel_reason: null,
      delivery_booked_at: null,
      delivery_updated_at: null,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };
    store.contracts = store.contracts || [];
    store.contracts.unshift(contract);
    saveStore(store);
    return { rows: [contract], rowCount: 1 };
  }

  // CONTRACTS: single contract lookup (with/without delivery filters)
  if (upper.startsWith('SELECT ') && upper.includes('FROM CONTRACTS WHERE ID = $1')) {
    const rows = (store.contracts || []).filter((c) => c.id === params[0]);
    return { rows, rowCount: rows.length };
  }

  // CONTRACTS: lookup by the courier waybill / Shiprocket order id (webhook sync)
  if (upper.startsWith('SELECT ') && upper.includes('FROM CONTRACTS WHERE DELIVERY_WAYBILL = $1 OR DELIVERY_ORDER_ID = $2')) {
    const waybill = params[0];
    const orderId = params[1];
    const rows = (store.contracts || []).filter(
      (c) => (waybill && c.delivery_waybill === waybill) || (orderId && c.delivery_order_id === orderId)
    );
    return { rows, rowCount: rows.length };
  }

  // CONTRACTS: generic UPDATE ... SET ... WHERE id = $n (status, delivery, timestamps)
  if (upper.startsWith('UPDATE CONTRACTS SET ')) {
    const setMatch = sql.match(/^UPDATE\s+contracts\s+SET\s+([\s\S]+?)\s+WHERE\s+([\s\S]+)$/i);
    if (setMatch) {
      const whereId = (setMatch[2].match(/\bid\s*=\s*\$(\d+)/i) || [])[1];
      const contractId = whereId ? params[Number(whereId) - 1] : null;
      const contract = (store.contracts || []).find((x) => x.id === contractId);
      if (!contract) return { rows: [], rowCount: 0 };

      const assignments = setMatch[1].split(',');
      for (const raw of assignments) {
        const eq = raw.indexOf('=');
        if (eq < 0) continue;
        const key = raw.slice(0, eq).trim().toLowerCase();
        if (!/^[a-z_][a-z0-9_]*$/.test(key)) continue;
        const expression = raw.slice(eq + 1).trim();

        if (/^now\(\)$/i.test(expression) || /^current_timestamp$/i.test(expression) || /^current_date$/i.test(expression)) {
          contract[key] = new Date().toISOString();
        } else if (/^case\s+when\s+\$\d+\s+then\s+now\(\)\s+else\s+[a-z_]+\s+end$/i.test(expression)) {
          const n = Number((expression.match(/\$(\d+)/) || [])[1]);
          if (params[n - 1] === true || params[n - 1] === 't' || params[n - 1] === 1) {
            contract[key] = new Date().toISOString();
          }
        } else if (/^case\s+when\s+\$\d+\s+is\s+not\s+null\s+then\s+\$\d+\s+else\s+[a-z_]+\s+end$/i.test(expression)) {
          const n = Number((expression.match(/\$(\d+)/) || [])[1]);
          if (params[n - 1] !== null && params[n - 1] !== undefined) {
            contract[key] = params[n - 1];
          }
        } else if (/^coalesce\(\s*\$\d+\s*,\s*[a-z_]+\s*\)$/i.test(expression)) {
          const n = Number((expression.match(/\$(\d+)/) || [])[1]);
          if (params[n - 1] !== null && params[n - 1] !== undefined) {
            contract[key] = params[n - 1];
          }
        } else if (/^\$\d+$/.test(expression)) {
          contract[key] = params[Number(expression.slice(1)) - 1];
        } else if (/^null$/i.test(expression)) {
          contract[key] = null;
        } else if (/^'[\s\S]*'$/.test(expression)) {
          contract[key] = expression.slice(1, -1);
        }
      }
      contract.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [contract], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // SHIPMENTS: persisted Shiprocket shipment + tracking records
  if (upper.startsWith('SELECT ') && upper.includes('FROM SHIPMENTS')) {
    store.shipments = store.shipments || [];
    let rows = [...store.shipments];
    const waybill = (sql.match(/WAYBILL\s*=\s*\$(\d+)/i) || [])[1];
    const awb = (sql.match(/AWB_CODE\s*=\s*\$(\d+)/i) || [])[1];
    const contractId = (sql.match(/CONTRACT_ID\s*=\s*\$(\d+)/i) || [])[1];
    const shipmentId = (sql.match(/\bSHIPMENT_ID\s*=\s*\$(\d+)/i) || [])[1];
    const orderId = (sql.match(/SHIPROCKET_ORDER_ID\s*=\s*\$(\d+)/i) || [])[1];
    const bookingId = (sql.match(/BOOKING_ID\s*=\s*\$(\d+)/i) || [])[1];
    const listingId = (sql.match(/\bLISTING_ID\s*=\s*\$(\d+)/i) || [])[1];
    const createdBy = (sql.match(/\bCREATED_BY\s*=\s*\$(\d+)/i) || [])[1];
    const idParam = /\bID\s*=\s*\$(\d+)/i.test(sql) ? (sql.match(/\bID\s*=\s*\$(\d+)/i) || [])[1] : null;

    const paramAt = (n) => (n ? params[Number(n) - 1] : null);
    const waybillValue = paramAt(waybill);
    const awbValue = paramAt(awb);
    const contractValue = paramAt(contractId);
    const shipmentIdValue = paramAt(shipmentId);
    const orderValue = paramAt(orderId);
    const bookingValue = paramAt(bookingId);
    const listingValue = paramAt(listingId);
    const createdByValue = paramAt(createdBy);
    const idValue = paramAt(idParam);

    if (listingValue || createdByValue) {
      rows = rows.filter(
        (s) =>
          (listingValue && String(s.listing_id) === String(listingValue)) ||
          (createdByValue && String(s.created_by) === String(createdByValue))
      );
    } else if (contractValue) {
      rows = rows.filter((s) => String(s.contract_id) === String(contractValue));
    } else if (waybillValue || awbValue) {
      rows = rows.filter(
        (s) => (waybillValue && s.waybill === waybillValue) || (awbValue && s.awb_code === awbValue)
      );
    } else if (orderValue || bookingValue) {
      rows = rows.filter(
        (s) => (orderValue && String(s.shiprocket_order_id) === String(orderValue)) || (bookingValue && s.booking_id === bookingValue)
      );
    } else if (shipmentIdValue) {
      rows = rows.filter((s) => String(s.shipment_id) === String(shipmentIdValue));
    } else if (idValue) {
      rows = rows.filter((s) => s.id === idValue);
    }

    rows.sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0));
    if (upper.includes('LIMIT 1')) rows = rows.slice(0, 1);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO SHIPMENTS')) {
    const colsMatch = sql.match(/INSERT\s+INTO\s+shipments\s*\(([\s\S]+?)\)\s*VALUES/i);
    const cols = colsMatch
      ? colsMatch[1].split(',').map((c) => c.trim().toLowerCase()).filter(Boolean)
      : [];
    const now = new Date().toISOString();
    const shipment = {
      id: uuidv4(),
      direction: 'reverse_pickup',
      status: 'ORDER_CREATED',
      recipient_names: [],
      contact_phones: [],
      delivery_addresses: [],
      scans: [],
      created_at: now,
      updated_at: now
    };
    cols.forEach((col, index) => {
      if (!/^[a-z_][a-z0-9_]*$/.test(col)) return;
      shipment[col] = params[index];
    });
    if (!shipment.created_at) shipment.created_at = now;
    shipment.updated_at = now;
    store.shipments = store.shipments || [];
    store.shipments.unshift(shipment);
    saveStore(store);
    return { rows: [shipment], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE SHIPMENTS SET ')) {
    const setMatch = sql.match(/^UPDATE\s+shipments\s+SET\s+([\s\S]+?)\s+WHERE\s+([\s\S]+)$/i);
    if (setMatch) {
      const whereMatch = setMatch[2];
      const pickParam = (column) => {
        const n = (whereMatch.match(new RegExp(`\\b${column}\\s*=\\s*\\$(\\d+)`, 'i')) || [])[1];
        return n ? params[Number(n) - 1] : null;
      };
      const shipmentId = pickParam('id');
      const waybill = pickParam('waybill');
      const awb = pickParam('awb_code');
      const contractId = pickParam('contract_id');
      const shipment = (store.shipments || []).find(
        (s) =>
          (shipmentId && s.id === shipmentId) ||
          (waybill && s.waybill === waybill) ||
          (awb && s.awb_code === awb) ||
          (contractId && String(s.contract_id) === String(contractId))
      );
      if (!shipment) return { rows: [], rowCount: 0 };

      const assignments = setMatch[1].split(',');
      for (const raw of assignments) {
        const eq = raw.indexOf('=');
        if (eq < 0) continue;
        const key = raw.slice(0, eq).trim().toLowerCase();
        if (!/^[a-z_][a-z0-9_]*$/.test(key)) continue;
        const expression = raw.slice(eq + 1).trim();

        if (/^now\(\)$/i.test(expression) || /^current_timestamp$/i.test(expression) || /^current_date$/i.test(expression)) {
          shipment[key] = new Date().toISOString();
        } else if (/^\$\d+$/.test(expression)) {
          shipment[key] = params[Number(expression.slice(1)) - 1];
        } else if (/^null$/i.test(expression)) {
          shipment[key] = null;
        } else if (/^'[\s\S]*'$/.test(expression)) {
          shipment[key] = expression.slice(1, -1);
        }
      }
      shipment.updated_at = new Date().toISOString();
      saveStore(store);
      return { rows: [shipment], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('DELETE FROM USERS WHERE ID = $1')) {
    const userId = params[0];
    const before = store.users.length;
    store.users = store.users.filter((u) => u.id !== userId);
    store.notifications = store.notifications.filter((n) => n.user_id !== userId);
    store.listings = store.listings.filter((l) => l.lender_id !== userId);
    if (store.users.length !== before) {
      saveStore(store);
      return { rows: [{ id: userId }], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.startsWith('INSERT INTO ESCROW')) {
    const [contract_id, amount_held, amount_released, status] = params;
    const entry = {
      id: uuidv4(),
      contract_id,
      amount_held: Number(amount_held || 0),
      amount_released: Number(amount_released || 0),
      status: status || 'held',
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString()
    };
    store.escrow = store.escrow || [];
    store.escrow.push(entry);
    saveStore(store);
    return { rows: [entry], rowCount: 1 };
  }

  if (upper.startsWith('SELECT ') && upper.includes('FROM ESCROW')) {
    const escrowItems = store.escrow || [];
    if (upper.includes('JOIN CONTRACTS C') && upper.includes('WHERE (C.RENTER_ID = $1 OR C.LENDER_ID = $1)')) {
      const uid = params[0];
      const matchingContracts = (store.contracts || []).filter((c) => c.renter_id === uid || c.lender_id === uid).map((c) => c.id);
      const rows = escrowItems.filter((e) => matchingContracts.includes(e.contract_id) && e.status === 'held');
      return { rows, rowCount: rows.length };
    }
    return { rows: escrowItems, rowCount: escrowItems.length };
  }

  if (upper.startsWith('INSERT INTO INSURANCE_POLICIES')) {
    const [contract_id, renter_id, lender_id, coverage_amount, premium_amount, status] = params;
    const policy = {
      id: uuidv4(),
      contract_id,
      renter_id,
      lender_id,
      coverage_amount: Number(coverage_amount || 0),
      premium_amount: Number(premium_amount || 0),
      status: status || 'active',
      created_at: new Date().toISOString(),
    };
    store.insurance = store.insurance || [];
    store.insurance.push(policy);
    saveStore(store);
    return { rows: [policy], rowCount: 1 };
  }

  // BANNERS QUERIES
  if (upper.startsWith('SELECT * FROM BANNERS WHERE IS_ACTIVE = TRUE') || (upper.includes('FROM BANNERS') && upper.includes('IS_ACTIVE = TRUE'))) {
    store.banners = store.banners || [...DEFAULT_BANNERS];
    const map = new Map();
    for (const b of store.banners) {
      if (b && b.id && b.is_active !== false) map.set(b.id, b);
    }
    const rows = Array.from(map.values()).sort((a, b) => (a.sort_order || 0) - (b.sort_order || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM BANNERS WHERE ID = $1')) {
    const id = params[0];
    const rows = (store.banners || []).filter((b) => b.id === id);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM BANNERS')) {
    store.banners = store.banners || [...DEFAULT_BANNERS];
    const map = new Map();
    for (const b of store.banners) {
      if (b && b.id) map.set(b.id, b);
    }
    const rows = Array.from(map.values()).sort((a, b) => (a.sort_order || 0) - (b.sort_order || 0));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO BANNERS')) {
    const [id, title, subtitle, badge, bg_color, image_url, has_arrow, link_type, link_target, is_active, sort_order] = params;
    const banner = {
      id: id || uuidv4(),
      title: title || '',
      subtitle: subtitle || '',
      badge: badge || '',
      bg_color: bg_color || 'navy',
      image_url: image_url || '',
      has_arrow: has_arrow !== undefined ? Boolean(has_arrow) : true,
      link_type: link_type || 'custom_page',
      link_target: link_target || '',
      is_active: is_active !== undefined ? Boolean(is_active) : true,
      sort_order: Number(sort_order) || 0,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };
    store.banners = store.banners || [];
    store.banners.push(banner);
    saveStore(store);
    return { rows: [banner], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE BANNERS')) {
    const [title, subtitle, badge, bg_color, image_url, has_arrow, link_type, link_target, is_active, sort_order, id] = params;
    store.banners = store.banners || [];
    const banner = store.banners.find((b) => b.id === id);
    if (!banner) return { rows: [], rowCount: 0 };
    if (title !== null && title !== undefined) banner.title = title;
    if (subtitle !== null && subtitle !== undefined) banner.subtitle = subtitle;
    if (badge !== null && badge !== undefined) banner.badge = badge;
    if (bg_color !== null && bg_color !== undefined) banner.bg_color = bg_color;
    if (image_url !== null && image_url !== undefined) banner.image_url = image_url;
    if (has_arrow !== null && has_arrow !== undefined) banner.has_arrow = Boolean(has_arrow);
    if (link_type !== null && link_type !== undefined) banner.link_type = link_type;
    if (link_target !== null && link_target !== undefined) banner.link_target = link_target;
    if (is_active !== null && is_active !== undefined) banner.is_active = Boolean(is_active);
    if (sort_order !== null && sort_order !== undefined) banner.sort_order = Number(sort_order);
    banner.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [banner], rowCount: 1 };
  }

  if (upper.startsWith('DELETE FROM BANNERS WHERE ID = $1')) {
    const id = params[0];
    const before = (store.banners || []).length;
    store.banners = (store.banners || []).filter((b) => b.id !== id);
    if (store.banners.length !== before) {
      saveStore(store);
      return { rows: [{ id }], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  // CUSTOM PAGES QUERIES
  if (upper.includes('FROM CUSTOM_PAGES') && upper.includes('WHERE IS_PUBLISHED = TRUE')) {
    store.custom_pages = store.custom_pages || [...DEFAULT_CUSTOM_PAGES];
    const map = new Map();
    for (const p of store.custom_pages) {
      if (p && p.slug && p.is_published !== false) map.set(p.slug, p);
    }
    const rows = Array.from(map.values());
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM CUSTOM_PAGES') && upper.includes('WHERE SLUG = $1')) {
    const slug = params[0];
    store.custom_pages = store.custom_pages || [...DEFAULT_CUSTOM_PAGES];
    const requirePublished = upper.includes('IS_PUBLISHED = TRUE');
    const rows = store.custom_pages.filter(
      (p) => p.slug === slug && (!requirePublished || p.is_published !== false)
    );
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT ID FROM CUSTOM_PAGES WHERE SLUG = $1')) {
    const slug = params[0];
    const exceptId = params[1];
    store.custom_pages = store.custom_pages || [...DEFAULT_CUSTOM_PAGES];
    const rows = store.custom_pages.filter((p) => p.slug === slug && (!exceptId || p.id !== exceptId)).map((p) => ({ id: p.id }));
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM CUSTOM_PAGES WHERE ID = $1')) {
    const id = params[0];
    const rows = (store.custom_pages || []).filter((p) => p.id === id);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('SELECT * FROM CUSTOM_PAGES')) {
    store.custom_pages = store.custom_pages || [...DEFAULT_CUSTOM_PAGES];
    const map = new Map();
    for (const p of store.custom_pages) {
      if (p && p.slug) map.set(p.slug, p);
    }
    const rows = Array.from(map.values());
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('INSERT INTO CUSTOM_PAGES')) {
    const [id, slug, title, subtitle, hero_image_url, content, cta_text, cta_link, is_published] = params;
    const page = {
      id: id || uuidv4(),
      slug: slug || '',
      title: title || '',
      subtitle: subtitle || '',
      hero_image_url: hero_image_url || '',
      content: content || '',
      cta_text: cta_text || 'Explore Now',
      cta_link: cta_link || 'selection',
      is_published: is_published !== undefined ? Boolean(is_published) : true,
      created_at: new Date().toISOString(),
      updated_at: new Date().toISOString(),
    };
    store.custom_pages = store.custom_pages || [];
    store.custom_pages.push(page);
    saveStore(store);
    return { rows: [page], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE CUSTOM_PAGES')) {
    const [title, slug, subtitle, hero_image_url, content, cta_text, cta_link, is_published, id] = params;
    store.custom_pages = store.custom_pages || [];
    const page = store.custom_pages.find((p) => p.id === id);
    if (!page) return { rows: [], rowCount: 0 };
    if (title !== null && title !== undefined) page.title = title;
    if (slug !== null && slug !== undefined) page.slug = slug;
    if (subtitle !== null && subtitle !== undefined) page.subtitle = subtitle;
    if (hero_image_url !== null && hero_image_url !== undefined) page.hero_image_url = hero_image_url;
    if (content !== null && content !== undefined) page.content = content;
    if (cta_text !== null && cta_text !== undefined) page.cta_text = cta_text;
    if (cta_link !== null && cta_link !== undefined) page.cta_link = cta_link;
    if (is_published !== null && is_published !== undefined) page.is_published = Boolean(is_published);
    page.updated_at = new Date().toISOString();
    saveStore(store);
    return { rows: [page], rowCount: 1 };
  }

  if (upper.startsWith('DELETE FROM CUSTOM_PAGES WHERE ID = $1')) {
    const id = params[0];
    const before = (store.custom_pages || []).length;
    store.custom_pages = (store.custom_pages || []).filter((p) => p.id !== id);
    if (store.custom_pages.length !== before) {
      saveStore(store);
      return { rows: [{ id }], rowCount: 1 };
    }
    return { rows: [], rowCount: 0 };
  }

  if (upper.includes('AS CITY') && upper.includes('IS_ADMIN IS NOT TRUE') && upper.includes('COUNT(*)')) {
    const users = (store.users || []).filter((u) => !u.is_admin);
    const listings = store.listings || [];
    const groups = new Map();
    for (const user of users) {
      let city = String(user.city || '').trim();
      if (!city) {
        const listing = listings.find((l) => l.lender_id === user.id && String(l.city || '').trim());
        city = listing ? String(listing.city).trim() : '';
      }
      const area = String(user.area || '').trim();
      const key = `${city}\u0000${area}`;
      groups.set(key, (groups.get(key) || 0) + 1);
    }
    const rows = Array.from(groups.entries()).map(([key, count]) => {
      const [city, area] = key.split('\u0000');
      return { city: city || null, area: area || null, users: count };
    });
    return { rows, rowCount: rows.length };
  }

  if (upper.includes('FROM NOTIFICATIONS N') && upper.includes('JOIN USERS U')) {
    const users = store.users || [];
    const rows = (store.notifications || [])
      .map((n) => {
        const u = users.find((x) => x.id === n.user_id) || {};
        return { ...n, user_name: u.full_name || 'User', user_email: u.email || null };
      })
      .sort((a, b) => new Date(b.created_at || 0) - new Date(a.created_at || 0))
      .slice(0, 200);
    return { rows, rowCount: rows.length };
  }

  if ((upper.startsWith('INSERT INTO NOTIFICATIONS') || (upper.startsWith('WITH RECIPIENTS') && upper.includes('INSERT INTO NOTIFICATIONS'))) && upper.includes('SELECT ID')) {
    const targeted = upper.includes('FROM RECIPIENTS') || upper.includes('IS_ADMIN IS NOT TRUE');
    let title, body, type, cityFilter = null, areaFilter = null;
    if (targeted) {
      [cityFilter, areaFilter, title, body, type] = params;
    } else {
      [title, body, type] = params;
    }
    const listings = store.listings || [];
    const rows = (store.users || [])
      .filter((u) => !u.is_admin)
      .filter((u) => {
        if (!cityFilter) return true;
        let city = String(u.city || '').trim();
        if (!city) {
          const listing = listings.find((l) => l.lender_id === u.id && String(l.city || '').trim());
          city = listing ? String(listing.city).trim() : '';
        }
        if (city.toLowerCase() !== String(cityFilter).trim().toLowerCase()) return false;
        if (areaFilter && String(u.area || '').trim().toLowerCase() !== String(areaFilter).trim().toLowerCase()) return false;
        return true;
      })
      .map((u) => {
        const n = {
          id: uuidv4(),
          user_id: u.id,
          title,
          body,
          type,
          read_at: null,
          created_at: new Date().toISOString(),
        };
        store.notifications = store.notifications || [];
        store.notifications.unshift(n);
        return { id: n.id };
      });
    saveStore(store);
    return { rows, rowCount: rows.length };
  }

  if (upper.startsWith('UPDATE REFERRALS SET STATUS = $1')) {
    const [status, id] = params;
    store.referrals = store.referrals || [];
    const referral = store.referrals.find((r) => r.id === id);
    if (!referral) return { rows: [], rowCount: 0 };
    referral.status = status;
    saveStore(store);
    return { rows: [referral], rowCount: 1 };
  }

  if (upper.startsWith('UPDATE INSURANCE_POLICIES SET STATUS = $1')) {
    const [status, id] = params;
    store.insurance_policies = store.insurance_policies || [];
    const policy = store.insurance_policies.find((p) => p.id === id);
    if (!policy) return { rows: [], rowCount: 0 };
    policy.status = status;
    saveStore(store);
    return { rows: [policy], rowCount: 1 };
  }

  if (upper.startsWith('DELETE FROM RATINGS WHERE ID = $1')) {
    const id = params[0];
    store.ratings = store.ratings || [];
    const rating = store.ratings.find((r) => r.id === id);
    if (!rating) return { rows: [], rowCount: 0 };
    store.ratings = store.ratings.filter((r) => r.id !== id);
    saveStore(store);
    return { rows: [rating], rowCount: 1 };
  }

  // GENERIC SAFE EMPTY FALLBACK
  return { rows: [], rowCount: 0 };
}

module.exports = { executeLocalQuery };

