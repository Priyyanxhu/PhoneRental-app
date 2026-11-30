const { pool } = require('../config/db');
const { v4: uuidv4 } = require('uuid');
const { SYNC_EVENTS } = require('../services/realtimeService');
const {
  LEGAL_PAGE_DEFINITIONS,
  LEGAL_SLUGS,
  ensureLegalPages,
} = require('../services/legalPages');

function slugify(text) {
  return String(text || '')
    .toLowerCase()
    .trim()
    .replace(/[^\w\s-]/g, '')
    .replace(/[\s_-]+/g, '-')
    .replace(/^-+|-+$/g, '');
}

const PAGES_SYNC_EVENT = SYNC_EVENTS.pagesUpdated || 'pages:updated';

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
    let { rows } = await pool.query(
      `SELECT * FROM custom_pages WHERE slug = $1 AND is_published = true LIMIT 1`,
      [slug]
    );
    if (!rows.length && LEGAL_SLUGS.includes(slug)) {
      await ensureLegalPages();
      ({ rows } = await pool.query(
        `SELECT * FROM custom_pages WHERE slug = $1 AND is_published = true LIMIT 1`,
        [slug]
      ));
    }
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
    await ensureLegalPages();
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

// Admin: GET /api/v1/admin/legal-pages
async function adminGetLegalPages(req, res) {
  try {
    await ensureLegalPages();
    const { rows } = await pool.query(`SELECT * FROM custom_pages ORDER BY created_at DESC`);
    const bySlug = new Map((rows || []).map((row) => [row.slug, row]));
    const pages = LEGAL_SLUGS.map((slug) => {
      const def = LEGAL_PAGE_DEFINITIONS.find((d) => d.slug === slug);
      return bySlug.get(slug) || def;
    }).filter(Boolean);
    return res.json({ pages });
  } catch (err) {
    console.error('adminGetLegalPages error:', err);
    return res.status(500).json({ error: 'Failed to load legal policies and agreement pages' });
  }
}

// Admin: PUT /api/v1/admin/legal-pages/:slug
async function adminUpdateLegalPage(req, res) {
  try {
    const { slug } = req.params;
    if (!LEGAL_SLUGS.includes(slug)) {
      return res.status(404).json({ error: 'Unknown legal policy document slug' });
    }

    const { title, subtitle, content, cta_text, is_published } = req.body || {};

    if (title !== undefined && !String(title).trim()) {
      return res.status(400).json({ error: 'Document title cannot be empty' });
    }
    if (title !== undefined && String(title).trim().length > 200) {
      return res.status(400).json({ error: 'Document title must be 200 characters or fewer' });
    }
    if (subtitle !== undefined && String(subtitle).trim().length > 400) {
      return res.status(400).json({ error: 'Document subtitle must be 400 characters or fewer' });
    }
    if (content !== undefined && !String(content).trim()) {
      return res.status(400).json({ error: 'Document content cannot be empty' });
    }
    if (content !== undefined && String(content).length > 100000) {
      return res.status(400).json({ error: 'Document content exceeds 100,000 characters' });
    }
    if (cta_text !== undefined && String(cta_text).trim().length > 100) {
      return res.status(400).json({ error: 'CTA label must be 100 characters or fewer' });
    }

    await ensureLegalPages();
    const { rows: existingRows } = await pool.query(
      `SELECT * FROM custom_pages WHERE slug = $1 LIMIT 1`,
      [slug]
    );
    if (!existingRows.length) {
      return res.status(404).json({ error: 'Legal page record not found' });
    }
    const existing = existingRows[0];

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
        title !== undefined ? String(title).trim() : null,
        null,
        subtitle !== undefined ? String(subtitle).trim() : null,
        null,
        content !== undefined ? String(content) : null,
        cta_text !== undefined ? String(cta_text).trim() : null,
        null,
        is_published !== undefined ? Boolean(is_published) : null,
        existing.id,
      ]
    );

    const updated = rows[0];
    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(PAGES_SYNC_EVENT, { id: updated.id, slug: updated.slug });
      broadcast(SYNC_EVENTS.dashboardInvalidated, { entity: 'legal_page', slug: updated.slug });
    }

    return res.json(updated);
  } catch (err) {
    console.error('adminUpdateLegalPage error:', err);
    return res.status(500).json({ error: 'Failed to update legal document' });
  }
}

// Admin: POST /api/v1/admin/legal-pages/:slug/reset
async function adminResetLegalPage(req, res) {
  try {
    const { slug } = req.params;
    const def = LEGAL_PAGE_DEFINITIONS.find((d) => d.slug === slug);
    if (!def) {
      return res.status(404).json({ error: 'Unknown legal policy document slug' });
    }

    await ensureLegalPages();
    const { rows: existingRows } = await pool.query(
      `SELECT * FROM custom_pages WHERE slug = $1 LIMIT 1`,
      [slug]
    );
    if (!existingRows.length) {
      return res.status(404).json({ error: 'Legal page record not found' });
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
        def.title,
        def.slug,
        def.subtitle,
        def.hero_image_url,
        def.content,
        def.cta_text,
        def.cta_link,
        true,
        existingRows[0].id,
      ]
    );

    const updated = rows[0];
    const broadcast = req.app?.get?.('broadcast');
    if (typeof broadcast === 'function') {
      broadcast(PAGES_SYNC_EVENT, { id: updated.id, slug: updated.slug, reset: true });
    }

    return res.json({ success: true, page: updated });
  } catch (err) {
    console.error('adminResetLegalPage error:', err);
    return res.status(500).json({ error: 'Failed to reset legal document' });
  }
}

module.exports = {
  getPublicPages,
  getPageBySlug,
  adminListPages,
  adminCreatePage,
  adminUpdatePage,
  adminDeletePage,
  adminGetLegalPages,
  adminUpdateLegalPage,
  adminResetLegalPage,
  PAGES_SYNC_EVENT,
};
