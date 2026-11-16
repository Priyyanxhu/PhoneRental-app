const { pool } = require('../config/db');
const { v4: uuidv4 } = require('uuid');

const VALID_COLORS = ['navy', 'white', 'green'];

// Public: GET /api/banners or /api/v1/banners
async function getPublicBanners(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT * FROM banners WHERE is_active = true ORDER BY sort_order ASC, created_at DESC`
    );
    res.json(rows);
  } catch (err) {
    console.error('getPublicBanners error:', err);
    res.status(500).json({ error: 'Failed to fetch banners' });
  }
}

// Admin: GET /api/v1/admin/banners
async function adminListBanners(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT * FROM banners ORDER BY sort_order ASC, created_at DESC`
    );
    res.json(rows);
  } catch (err) {
    console.error('adminListBanners error:', err);
    res.status(500).json({ error: 'Failed to fetch banners' });
  }
}

// Admin: POST /api/v1/admin/banners
async function adminCreateBanner(req, res) {
  try {
    const {
      title,
      subtitle = '',
      badge = '',
      bg_color = 'navy',
      image_url = '',
      has_arrow = true,
      link_type = 'custom_page',
      link_target = '',
      is_active = true,
      sort_order = 0,
    } = req.body;

    if (!title || !title.trim()) {
      return res.status(400).json({ error: 'Banner title is required' });
    }

    const cleanColor = String(bg_color).toLowerCase().trim();
    if (!VALID_COLORS.includes(cleanColor)) {
      return res.status(400).json({
        error: `Invalid background color. Allowed choices: ${VALID_COLORS.join(', ')}`
      });
    }

    const id = uuidv4();
    const { rows } = await pool.query(
      `INSERT INTO banners (id, title, subtitle, badge, bg_color, image_url, has_arrow, link_type, link_target, is_active, sort_order, created_at, updated_at)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, $10, $11, NOW(), NOW())
       RETURNING *`,
      [
        id,
        title.trim(),
        subtitle.trim(),
        badge.trim(),
        cleanColor,
        image_url.trim(),
        Boolean(has_arrow),
        link_type,
        link_target.trim(),
        is_active !== undefined ? Boolean(is_active) : true,
        Number(sort_order) || 0
      ]
    );

    res.status(201).json(rows[0]);
  } catch (err) {
    console.error('adminCreateBanner error:', err);
    res.status(500).json({ error: 'Failed to create banner' });
  }
}

// Admin: PUT /api/v1/admin/banners/:id
async function adminUpdateBanner(req, res) {
  try {
    const { id } = req.params;
    const {
      title,
      subtitle,
      badge,
      bg_color,
      image_url,
      has_arrow,
      link_type,
      link_target,
      is_active,
      sort_order,
    } = req.body;

    if (bg_color !== undefined) {
      const cleanColor = String(bg_color).toLowerCase().trim();
      if (!VALID_COLORS.includes(cleanColor)) {
        return res.status(400).json({
          error: `Invalid background color. Allowed choices: ${VALID_COLORS.join(', ')}`
        });
      }
    }

    const { rows } = await pool.query(
      `UPDATE banners
       SET title = COALESCE($1, title),
           subtitle = COALESCE($2, subtitle),
           badge = COALESCE($3, badge),
           bg_color = COALESCE($4, bg_color),
           image_url = COALESCE($5, image_url),
           has_arrow = COALESCE($6, has_arrow),
           link_type = COALESCE($7, link_type),
           link_target = COALESCE($8, link_target),
           is_active = COALESCE($9, is_active),
           sort_order = COALESCE($10, sort_order),
           updated_at = NOW()
       WHERE id = $11
       RETURNING *`,
      [
        title !== undefined ? title.trim() : null,
        subtitle !== undefined ? subtitle.trim() : null,
        badge !== undefined ? badge.trim() : null,
        bg_color !== undefined ? String(bg_color).toLowerCase().trim() : null,
        image_url !== undefined ? image_url.trim() : null,
        has_arrow !== undefined ? Boolean(has_arrow) : null,
        link_type !== undefined ? link_type : null,
        link_target !== undefined ? link_target.trim() : null,
        is_active !== undefined ? Boolean(is_active) : null,
        sort_order !== undefined ? Number(sort_order) : null,
        id
      ]
    );

    if (!rows.length) {
      return res.status(404).json({ error: 'Banner not found' });
    }

    res.json(rows[0]);
  } catch (err) {
    console.error('adminUpdateBanner error:', err);
    res.status(500).json({ error: 'Failed to update banner' });
  }
}

// Admin: DELETE /api/v1/admin/banners/:id
async function adminDeleteBanner(req, res) {
  try {
    const { id } = req.params;
    const { rows } = await pool.query(`DELETE FROM banners WHERE id = $1 RETURNING id`, [id]);
    if (!rows.length) {
      return res.status(404).json({ error: 'Banner not found' });
    }
    res.json({ success: true, id });
  } catch (err) {
    console.error('adminDeleteBanner error:', err);
    res.status(500).json({ error: 'Failed to delete banner' });
  }
}

module.exports = {
  getPublicBanners,
  adminListBanners,
  adminCreateBanner,
  adminUpdateBanner,
  adminDeleteBanner,
};
