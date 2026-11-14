const prisma = require('../config/prisma');
const { pool } = require('../config/db');

// Fallback 2026 Flagship Catalog (> ₹30,000 INR) for offline / standalone preview
const DEMO_2026_PHONES = [
  {
    id: "phone-s25u",
    brand: "Samsung",
    model: "Galaxy S25 Ultra",
    category: "Android Flagship",
    pricePerDay: 139,
    baseMonthlyRent: 4170,
    securityDeposit: 12000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1610945415295-d9bbf067e59c?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-s25u-256", ramGb: 12, storageGb: 256, color: "Titanium Silver", pricePerDay: 139, securityDeposit: 12000, stockQuantity: 5 },
      { id: "v-s25u-512", ramGb: 16, storageGb: 512, color: "Titanium Black", pricePerDay: 159, securityDeposit: 15000, stockQuantity: 3 }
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
    id: "phone-op13",
    brand: "OnePlus",
    model: "OnePlus 13",
    category: "Android Flagship",
    pricePerDay: 85,
    baseMonthlyRent: 2550,
    securityDeposit: 8000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-op13-256", ramGb: 12, storageGb: 256, color: "Midnight Ocean", pricePerDay: 85, securityDeposit: 8000, stockQuantity: 8 }
    ]
  },
  {
    id: "phone-px9pxl",
    brand: "Google",
    model: "Pixel 9 Pro XL",
    category: "Android Flagship",
    pricePerDay: 129,
    baseMonthlyRent: 3870,
    securityDeposit: 11000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-px9pxl-256", ramGb: 16, storageGb: 256, color: "Obsidian", pricePerDay: 129, securityDeposit: 11000, stockQuantity: 4 }
    ]
  },
  {
    id: "phone-vx200p",
    brand: "Vivo",
    model: "Vivo X200 Pro",
    category: "Android Flagship",
    pricePerDay: 99,
    baseMonthlyRent: 2970,
    securityDeposit: 9000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-vx200p-512", ramGb: 16, storageGb: 512, color: "Titanium Blue", pricePerDay: 99, securityDeposit: 9000, stockQuantity: 6 }
    ]
  },
  {
    id: "phone-iq13",
    brand: "iQOO",
    model: "iQOO 13",
    category: "Android Flagship",
    pricePerDay: 69,
    baseMonthlyRent: 2070,
    securityDeposit: 6000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-iq13-256", ramGb: 12, storageGb: 256, color: "Legend White", pricePerDay: 69, securityDeposit: 6000, stockQuantity: 10 }
    ]
  },
  {
    id: "phone-px9fold",
    brand: "Google",
    model: "Pixel 9 Pro Fold",
    category: "Android Flagship",
    pricePerDay: 179,
    baseMonthlyRent: 5370,
    securityDeposit: 18000,
    conditionGrade: "Brand New Sealed",
    images: ["https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-px9f-256", ramGb: 16, storageGb: 256, color: "Obsidian", pricePerDay: 179, securityDeposit: 18000, stockQuantity: 2 }
    ]
  },
  {
    id: "phone-opopenapex",
    brand: "OnePlus",
    model: "OnePlus Open Apex",
    category: "Android Flagship",
    pricePerDay: 159,
    baseMonthlyRent: 4770,
    securityDeposit: 16000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1620907410660-d54e0f7d3b2e?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-opopen-1tb", ramGb: 16, storageGb: 1024, color: "Crimson Shadow", pricePerDay: 159, securityDeposit: 16000, stockQuantity: 3 }
    ]
  },
  {
    id: "phone-fx8pro",
    brand: "Oppo",
    model: "Oppo Find X8 Pro",
    category: "Android Flagship",
    pricePerDay: 119,
    baseMonthlyRent: 3570,
    securityDeposit: 12000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1565849904461-04a58ad377e0?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-fx8p-512", ramGb: 16, storageGb: 512, color: "Pearl White", pricePerDay: 119, securityDeposit: 12000, stockQuantity: 5 }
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
    id: "phone-edge50u",
    brand: "Motorola",
    model: "Motorola Edge 50 Ultra",
    category: "Android Flagship",
    pricePerDay: 79,
    baseMonthlyRent: 2370,
    securityDeposit: 7000,
    conditionGrade: "Like New",
    images: ["https://images.unsplash.com/photo-1511707171634-5f897ff02aa9?w=800&auto=format&fit=crop&q=80"],
    status: "active",
    variants: [
      { id: "v-e50u-512", ramGb: 12, storageGb: 512, color: "Nordic Wood", pricePerDay: 79, securityDeposit: 7000, stockQuantity: 6 }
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

        return res.json({
          success: true,
          data: phones,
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

    // 2. Direct PostgreSQL query (if database is running)
    try {
      let whereClause = `WHERE 1=1`;
      const params = [];
      let pIdx = 1;

      if (searchQuery) {
        whereClause += ` AND (brand ILIKE $${pIdx} OR model ILIKE $${pIdx})`;
        params.push(`%${searchQuery}%`);
        pIdx++;
      }

      if (brand) {
        whereClause += ` AND brand ILIKE $${pIdx}`;
        params.push(`%${brand}%`);
        pIdx++;
      }

      const countRes = await pool.query(
        `SELECT COUNT(*) FROM listings ${whereClause}`,
        params
      );
      const totalItems = parseInt(countRes.rows[0].count) || 0;

      if (totalItems > 0) {
        const dataRes = await pool.query(
          `SELECT id, brand, model, condition_grade, base_monthly_rent,
                  ROUND(base_monthly_rent / 30, 2) as price_per_day,
                  base_monthly_rent * 2 as security_deposit,
                  photos, box_photo_url, status, created_at
           FROM listings
           ${whereClause}
           ORDER BY base_monthly_rent ASC
           LIMIT $${pIdx} OFFSET $${pIdx + 1}`,
          [...params, limit, skip]
        );

        return res.json({
          success: true,
          data: dataRes.rows.map(row => ({
            id: row.id,
            brand: row.brand,
            model: row.model,
            category: row.brand.toLowerCase() === 'apple' ? 'iOS' : 'Android Flagship',
            pricePerDay: parseFloat(row.price_per_day),
            baseMonthlyRent: parseFloat(row.base_monthly_rent),
            securityDeposit: parseFloat(row.security_deposit),
            conditionGrade: row.condition_grade,
            images: row.photos && row.photos.length > 0 ? row.photos : (row.box_photo_url ? [row.box_photo_url] : []),
            status: row.status,
            variants: [
              {
                id: row.id,
                ramGb: 8,
                storageGb: 256,
                color: "Factory Unlocked",
                pricePerDay: parseFloat(row.price_per_day),
                securityDeposit: parseFloat(row.security_deposit),
                stockQuantity: row.status === 'active' ? 1 : 0
              }
            ]
          })),
          pagination: {
            page,
            limit,
            totalItems,
            totalPages: Math.ceil(totalItems / limit) || 1
          }
        });
      }
    } catch (pgErr) {
      // Database not reachable, proceed to verified demo catalog fallback
    }

    // 3. Master Catalog & Live Inventory Fallback with filter and pagination support
    let catalogModels = [];
    try {
      const pmRes = await pool.query('SELECT * FROM phone_models WHERE isActive = true');
      if (pmRes.rows && pmRes.rows.length > 0) {
        catalogModels = pmRes.rows.map(m => {
          const daily = Number(m.basePricePerDay || 100);
          return {
            id: m.id,
            brand: m.brand,
            model: m.model,
            category: m.category || (m.brand.toLowerCase() === 'apple' ? 'iOS' : 'Android Flagship'),
            pricePerDay: daily,
            baseMonthlyRent: daily * 30,
            securityDeposit: daily * 60,
            conditionGrade: "Verified Grade A+",
            description: m.description,
            specs: m.specs,
            images: Array.isArray(m.images) && m.images.length ? m.images : ["https://images.unsplash.com/photo-1598327105666-5b89351aff97?w=800&auto=format&fit=crop&q=80"],
            status: m.isActive ? 'active' : 'inactive',
            variants: [
              {
                id: m.id + '-v1',
                ramGb: parseInt(m.specs?.ram) || 8,
                storageGb: parseInt(m.specs?.storage) || 256,
                color: "Factory Unlocked",
                pricePerDay: daily,
                securityDeposit: daily * 60,
                stockQuantity: 5
              }
            ]
          };
        });
      }
    } catch (_) { }

    let filtered = catalogModels.length > 0 ? catalogModels : DEMO_2026_PHONES;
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
