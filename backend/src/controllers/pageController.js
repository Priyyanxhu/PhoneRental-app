const { pool } = require('../config/db');
const { v4: uuidv4 } = require('uuid');
const { SYNC_EVENTS } = require('../services/realtimeService');

function slugify(text) {
  return String(text || '')
    .toLowerCase()
    .trim()
    .replace(/[^\w\s-]/g, '')
    .replace(/[\s_-]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

const PAGES_SYNC_EVENT = 'pages:updated';

// Public: GET /api/pages or /api/v1/pages
async function getPublicPages(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT id, slug, title, subtitle, hero_image_url, cta_text, cta_link, is_published, created_at, updated_at
       FROM custom_pages WHERE is_published = true ORDER BY created_at DESC`
    );
    res.json(rows);
  } catch (err) {
    console.error('getPublicPages error:', err);
    res.status(500).json({ error: 'Failed to fetch pages' });
  }
}

// Public: GET /api/pages/:slug or /api/v1/pages/:slug
async function getPageBySlug(req, res) {
  try {
    const { slug } = req.params;
    const { rows } = await pool.query(
      `SELECT * FROM custom_pages WHERE slug = $1 AND is_published = true LIMIT 1`,
      [slug]
    );
    if (!rows.length) {
      return res.status(404).json({ error: 'Page not found' });
    }
    res.json(rows[0]);
  } catch (err) {
    console.error('getPageBySlug error:', err);
    res.status(500).json({ error: 'Failed to fetch page' });
  }
}

// Admin: GET /api/v1/admin/pages
async function adminListPages(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT * FROM custom_pages ORDER BY created_at DESC`
    );
    res.json(rows);
  } catch (err) {
    console.error('adminListPages error:', err);
    res.status(500).json({ error: 'Failed to fetch pages' });
  }
}

// Admin: POST /api/v1/admin/pages
async function adminCreatePage(req, res) {
  try {
    const {
      title,
      slug,
      subtitle = '',
      hero_image_url = '',
      content = '',
      cta_text = 'Explore Now',
      cta_link = 'selection',
      is_published = true,
    } = req.body;

    if (!title || !title.trim()) {
      return res.status(400).json({ error: 'Page title is required' });
    }

    const finalSlug = slugify(slug || title);
    if (!finalSlug) {
      return res.status(400).json({ error: 'Valid page slug is required' });
    }

    const { rows: existing } = await pool.query(
      `SELECT id FROM custom_pages WHERE slug = $1`,
      [finalSlug]
    );
    if (existing.length) {
      return res.status(409).json({ error: 'A page with this slug already exists' });
    }

    const id = uuidv4();
    const { rows } = await pool.query(
      `INSERT INTO custom_pages (id, slug, title, subtitle, hero_image_url, content, cta_text, cta_link, is_published, created_at, updated_at)
       VALUES ($1, $2, $3, $4, $5, $6, $7, $8, $9, NOW(), NOW())
       RETURNING *`,
      [
        id,
        finalSlug,
        title.trim(),
        subtitle.trim(),
        hero_image_url.trim(),
        content,
        cta_text.trim(),
        cta_link.trim(),
        is_published !== undefined ? Boolean(is_published) : true
      ]
    );

    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(PAGES_SYNC_EVENT, { id: rows[0].id, slug: rows[0].slug });
    }

    res.status(201).json(rows[0]);
  } catch (err) {
    console.error('adminCreatePage error:', err);
    res.status(500).json({ error: 'Failed to create page' });
  }
}

// Admin: PUT /api/v1/admin/pages/:id
async function adminUpdatePage(req, res) {
  try {
    const { id } = req.params;
    const {
      title,
      slug,
      subtitle,
      hero_image_url,
      content,
      cta_text,
      cta_link,
      is_published,
    } = req.body;

    let finalSlug = undefined;
    if (slug) {
      finalSlug = slugify(slug);
      const { rows: existing } = await pool.query(
        `SELECT id FROM custom_pages WHERE slug = $1 AND id != $2`,
        [finalSlug, id]
      );
      if (existing.length) {
        return res.status(409).json({ error: 'Another page with this slug already exists' });
      }
    }

    const { rows } = await pool.query(
      `UPDATE custom_pages
       SET title = COALESCE($1, title),
           slug = COALESCE($2, slug),
           subtitle = COALESCE($3, subtitle),
           hero_image_url = COALESCE($4, hero_image_url),
           content = COALESCE($5, content),
           cta_text = COALESCE($6, cta_text),
           cta_link = COALESCE($7, cta_link),
           is_published = COALESCE($8, is_published),
           updated_at = NOW()
       WHERE id = $9
       RETURNING *`,
      [
        title !== undefined ? title.trim() : null,
        finalSlug !== undefined ? finalSlug : null,
        subtitle !== undefined ? subtitle.trim() : null,
        hero_image_url !== undefined ? hero_image_url.trim() : null,
        content !== undefined ? content : null,
        cta_text !== undefined ? cta_text.trim() : null,
        cta_link !== undefined ? cta_link.trim() : null,
        is_published !== undefined ? Boolean(is_published) : null,
        id
      ]
    );

    if (!rows.length) {
      return res.status(404).json({ error: 'Page not found' });
    }

    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(PAGES_SYNC_EVENT, { id: rows[0].id, slug: rows[0].slug });
    }

    res.json(rows[0]);
  } catch (err) {
    console.error('adminUpdatePage error:', err);
    res.status(500).json({ error: 'Failed to update page' });
  }
}

// Admin: DELETE /api/v1/admin/pages/:id
async function adminDeletePage(req, res) {
  try {
    const { id } = req.params;
    const { rows } = await pool.query(`DELETE FROM custom_pages WHERE id = $1 RETURNING id, slug`, [id]);
    if (!rows.length) {
      return res.status(404).json({ error: 'Page not found' });
    }

    const broadcast = req.app.get('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(PAGES_SYNC_EVENT, { id, slug: rows[0].slug, deleted: true });
    }

    res.json({ success: true, id });
  } catch (err) {
    console.error('adminDeletePage error:', err);
    res.status(500).json({ error: 'Failed to delete page' });
  }
}

module.exports = {
  getPublicPages,
  getPageBySlug,
  adminListPages,
  adminCreatePage,
  adminUpdatePage,
  adminDeletePage,
  PAGES_SYNC_EVENT,
};
