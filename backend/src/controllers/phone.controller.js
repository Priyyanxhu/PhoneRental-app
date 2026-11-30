const prisma = require('../config/prisma');
const { pool } = require('../config/db');
const { getFullImageUrl } = require('../config/url');

// Fallback 2026 Flagship Catalog (> ₹30,000 INR) for offline / standalone preview
const DEMO_2026_PHONES = [
  {
    id: "device-samsung-galaxy-s26-ultra-5g",
    brand: "Samsung",
    model: "Galaxy S26 Ultra 5G",
    category: "Android Flagship",
    pricePerDay: 149,
    baseMonthlyRent: 3999,
    securityDeposit: 7999,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcTShtBBIRM_Go44vKv4jFREr-JkTCN22NlyI3jAQPF9qQ&s=10"],
    status: "active",
    variants: [
      { id: "v-s26u-256", ramGb: 12, storageGb: 256, color: "Titanium Silver", pricePerDay: 149, securityDeposit: 7999, stockQuantity: 5 },
      { id: "v-s26u-512", ramGb: 16, storageGb: 512, color: "Titanium Black", pricePerDay: 169, securityDeposit: 9999, stockQuantity: 3 }
    ]
  },
  {
    id: "phone-ip16pm",
    brand: "Apple",
    model: "iPhone 16 Pro Max",
    category: "iOS",
    pricePerDay: 149,
    baseMonthlyRent: 4470,
    securityDeposit: 15000,
    conditionGrade: "Brand New Sealed",
    images: ["https://images.unsplash.com/photo-1695048133142-1a20484d2569?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-16pm-256", ramGb: 8, storageGb: 256, color: "Desert Titanium", pricePerDay: 149, securityDeposit: 15000, stockQuantity: 4 }
    ]
  },
  {
    id: "57c9ff0a-a7b1-450c-bcbe-9d99e8201a68",
    brand: "OnePlus",
    model: "OnePlus Nord 6 5G",
    category: "Android Flagship",
    pricePerDay: 85,
    baseMonthlyRent: 2550,
    securityDeposit: 5100,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoHLIvafvtPJsAqEq2gxqCE3YVMFXUzuPYlUzt09IeoA&s=10"],
    status: "active",
    variants: [
      { id: "v-nord6-256", ramGb: 12, storageGb: 256, color: "Obsidian Black", pricePerDay: 85, securityDeposit: 5100, stockQuantity: 8 }
    ]
  },
  {
    id: "device-google-pixel-11-pro-xl-5g",
    brand: "Google",
    model: "Pixel 11 Pro XL 5G",
    category: "Android Flagship",
    pricePerDay: 129,
    baseMonthlyRent: 3870,
    securityDeposit: 7740,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoYGCBDGom68wr1X-LPf3lwoCFClLj1FDfklTEHfSEZw&s=10"],
    status: "active",
    variants: [
      { id: "v-px11pxl-256", ramGb: 16, storageGb: 256, color: "Obsidian", pricePerDay: 129, securityDeposit: 7740, stockQuantity: 4 }
    ]
  },
  {
    id: "device-vivo-vivo-x300-ultra-5g",
    brand: "Vivo",
    model: "Vivo X300 ultra 5G",
    category: "Android Flagship",
    pricePerDay: 139,
    baseMonthlyRent: 3999,
    securityDeposit: 7999,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQWau1p1Gx15fk89z91l8a_lqhsZTpvNNrWTIGtiX8p7Q&s=10"],
    status: "active",
    variants: [
      { id: "v-vx300u-512", ramGb: 16, storageGb: 512, color: "Victory Green", pricePerDay: 139, securityDeposit: 7999, stockQuantity: 6 }
    ]
  },
  {
    id: "device-iqoo-iqoo-15r-5g",
    brand: "iQOO",
    model: "IQOO 15R 5G",
    category: "Android Flagship",
    pricePerDay: 89,
    baseMonthlyRent: 2499,
    securityDeposit: 4999,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQT8ZxdAQMjMYMW32ThlHJFTkXNm3hzWAgnLVvNO9ZNiw&s=10"],
    status: "active",
    variants: [
      { id: "v-iq15r-256", ramGb: 12, storageGb: 256, color: "Triumph Silver", pricePerDay: 89, securityDeposit: 4999, stockQuantity: 10 }
    ]
  },
  {
    id: "device-google-pixel-11-pro-fold",
    brand: "Google",
    model: "Pixel 11 Pro Fold",
    category: "Android Flagship",
    pricePerDay: 179,
    baseMonthlyRent: 5370,
    securityDeposit: 18000,
    conditionGrade: "Brand New Sealed",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcQ0RrQvV_R_t1vKGLMqEgdD0-ppr72O-RXqXSGvO3bNwA&s"],
    status: "active",
    variants: [
      { id: "v-px11f-256", ramGb: 16, storageGb: 256, color: "Obsidian", pricePerDay: 179, securityDeposit: 18000, stockQuantity: 2 }
    ]
  },
  {
    id: "66229d59-463a-46fb-afa1-9db9123d0ce5",
    brand: "OnePlus",
    model: "OnePlus Nord CE 6 5G",
    category: "Android Mid-Range",
    pricePerDay: 69,
    baseMonthlyRent: 2070,
    securityDeposit: 4140,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRoFHU_RXnnp1LSV4PcZDYesckpx0xCaehb1Tb2iXYM4Q&s"],
    status: "active",
    variants: [
      { id: "v-nordce6-128", ramGb: 8, storageGb: 128, color: "Celadon", pricePerDay: 69, securityDeposit: 4140, stockQuantity: 5 }
    ]
  },
  {
    id: "device-oppo-oppo-find-x10-pro-max-5g",
    brand: "Oppo",
    model: "Oppo Find X10 pro max 5G",
    category: "Android Flagship",
    pricePerDay: 149,
    baseMonthlyRent: 4299,
    securityDeposit: 8599,
    conditionGrade: "Like New",
    images: ["https://encrypted-tbn0.gstatic.com/images?q=tbn:ANd9GcRa57Vs8V4m2Lc6wu7zW--YEyTkxs6tQpFHu_PVhdrtWA&s=10"],
    status: "active",
    variants: [
      { id: "v-fx10pm-512", ramGb: 16, storageGb: 512, color: "Obsidian Black", pricePerDay: 149, securityDeposit: 8599, stockQuantity: 5 }
    ]
  },
  {
    id: "phone-mi15p",
    brand: "Xiaomi",
    model: "Xiaomi 15 Pro",
    category: "Android Flagship",
    pricePerDay: 109,
    baseMonthlyRent: 3270,
    securityDeposit: 10000,
    conditionGrade: "Brand New Sealed",
    images: ["https://images.unsplash.com/photo-1580910051074-3eb694886505?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-mi15p-512", ramGb: 16, storageGb: 512, color: "Liquid Silver", pricePerDay: 109, securityDeposit: 10000, stockQuantity: 4 }
    ]
  },
  {
    id: "phone-rog9p",
    brand: "Asus",
    model: "Asus ROG 9 Pro",
    category: "Android Flagship",
    pricePerDay: 125,
    baseMonthlyRent: 3750,
    securityDeposit: 11000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-rog9p-512", ramGb: 16, storageGb: 512, color: "Phantom Black", pricePerDay: 125, securityDeposit: 11000, stockQuantity: 3 }
    ]
  },
  {
    id: "device-motorola-motorola-signature",
    brand: "Motorola",
    model: "Motorola signature",
    category: "Android Flagship",
    pricePerDay: 99,
    baseMonthlyRent: 2899,
    securityDeposit: 5799,
    conditionGrade: "Like New",
    images: ["https://fdn2.gsmarena.com/vv/bigpic/motorola-signature.jpg"],
    status: "active",
    variants: [
      { id: "v-msig-512", ramGb: 12, storageGb: 512, color: "Pantone Martini Olive", pricePerDay: 99, securityDeposit: 5799, stockQuantity: 6 }
    ]
  }
];

/**
 * GET /api/phones
 * Pagination, full-text search, category/brand & price range filtering
 */
async function getPhones(req, res, next) {
  try {
    const page = Math.max(1, parseInt(req.query.page) || 1);
    const limit = Math.min(50, Math.max(1, parseInt(req.query.limit) || 10));
    const skip = (page - 1) * limit;

    const { search, q, category, brand, minPrice, maxPrice } = req.query;
    const searchQuery = (search || q || '').toLowerCase();

    // 1. If Prisma is active and connected
    if (!prisma.$isFallback && prisma.phone) {
      try {
        const where = {
          isActive: true,
          ...(category && { category: { equals: category, mode: 'insensitive' } }),
          ...(brand && { brand: { equals: brand, mode: 'insensitive' } }),
          ...(minPrice || maxPrice ? {
            basePricePerDay: {
              ...(minPrice && { gte: parseFloat(minPrice) }),
              ...(maxPrice && { lte: parseFloat(maxPrice) })
            }
          } : {}),
          ...(searchQuery && {
            OR: [
              { brand: { contains: searchQuery, mode: 'insensitive' } },
              { model: { contains: searchQuery, mode: 'insensitive' } }
            ]
          })
        };

        const [total, phones] = await Promise.all([
          prisma.phone.count({ where }),
          prisma.phone.findMany({
            where,
            skip,
            take: limit,
            include: {
              variants: { where: { isActive: true } }
            },
            orderBy: { basePricePerDay: 'asc' }
          })
        ]);

        const enriched = phones.map(p => {
          const img = p.images?.[0] || p.imageUrl || null;
          return {
            ...p,
            imageUrl: img,
            image_url: img,
            fullImageUrl: getFullImageUrl(img)
          };
        });

        return res.json({
          success: true,
          data: enriched,
          pagination: {
            page,
            limit,
            totalItems: total,
            totalPages: Math.ceil(total / limit)
          }
        });
      } catch (prismaErr) {
        // Fallback to PostgreSQL or catalog
      }
    }

    // 2. Master Catalog from phone_models (where admin adds phones)
    let catalogModels = [];
    try {
      let pmWhere = `WHERE is_active = true`;
      const pmParams = [];
      let pmIdx = 1;
      if (searchQuery) {
        pmWhere += ` AND (brand ILIKE $${pmIdx} OR model ILIKE $${pmIdx})`;
        pmParams.push(`%${searchQuery}%`);
        pmIdx++;
      }
      if (brand) {
        pmWhere += ` AND brand ILIKE $${pmIdx}`;
        pmParams.push(`%${brand}%`);
        pmIdx++;
      }
      const pmRes = await pool.query(`SELECT * FROM phone_models ${pmWhere} ORDER BY brand ASC, model ASC`, pmParams);
      if (pmRes.rows && pmRes.rows.length > 0) {
        catalogModels = pmRes.rows.map(m => {
          let specs = m.specs;
          if (typeof specs === 'string') {
            try { specs = JSON.parse(specs); } catch (_) { specs = {}; }
          }
          specs = specs || {};
          const daily = Number(specs.basePricePerDay || 100);
          const img = (Array.isArray(specs.images) && specs.images[0]) || specs.imageUrl || m.image_url || '/images/phones/category_phone.png';
          const imgList = Array.isArray(specs.images) && specs.images.length ? specs.images : [img];
          return {
            id: m.id,
            brand: m.brand,
            model: m.model,
            category: specs.category || (m.brand.toLowerCase() === 'apple' ? 'iOS' : 'Android Flagship'),
            pricePerDay: daily,
            baseMonthlyRent: specs.baseMonthlyRent || daily * 30,
            securityDeposit: specs.securityDeposit || daily * 60,
            conditionGrade: "Verified Grade A+",
            description: specs.description || null,
            specs,
            images: imgList,
            imageUrl: img,
            image_url: img,
            fullImageUrl: getFullImageUrl(img),
            status: m.is_active ? 'active' : 'inactive',
            variants: [
              {
                id: m.id + '-v1',
                ramGb: parseInt(specs.ram) || 8,
                storageGb: parseInt(specs.storage) || 256,
                color: "Factory Unlocked",
                pricePerDay: daily,
                securityDeposit: specs.securityDeposit || daily * 60,
                stockQuantity: 5
              }
            ]
          };
        });
      }
    } catch (_) { }

    let filtered = catalogModels.length > 0 ? catalogModels : DEMO_2026_PHONES;
    if (filtered.length > 0 && 'fullImageUrl' in filtered[0]) {
      filtered = filtered.map(p => ({
        ...p,
        fullImageUrl: p.fullImageUrl
      }));
    } else {
      filtered = filtered.map(p => ({
        ...p,
        fullImageUrl: getFullImageUrl((Array.isArray(p.images) && p.images[0]) || p.imageUrl || null)
      }));
    }
    if (searchQuery) {
      filtered = filtered.filter(p => p.brand.toLowerCase().includes(searchQuery) || p.model.toLowerCase().includes(searchQuery));
    }
    if (brand) {
      filtered = filtered.filter(p => p.brand.toLowerCase() === brand.toLowerCase());
    }
    if (category) {
      filtered = filtered.filter(p => p.category.toLowerCase() === category.toLowerCase());
    }
    if (minPrice) {
      filtered = filtered.filter(p => p.pricePerDay >= parseFloat(minPrice));
    }
    if (maxPrice) {
      filtered = filtered.filter(p => p.pricePerDay <= parseFloat(maxPrice));
    }

    const totalItems = filtered.length;
    const paginated = filtered.slice(skip, skip + limit);

    return res.json({
      success: true,
      data: paginated,
      pagination: {
        page,
        limit,
        totalItems,
        totalPages: Math.ceil(totalItems / limit) || 1
      }
    });

  } catch (err) {
    next(err);
  }
}

module.exports = { getPhones };
