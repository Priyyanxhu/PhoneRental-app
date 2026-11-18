const { pool } = require('../config/db');
const { notify } = require('../services/notificationService');

const UUID_RE = /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i;

async function writeAudit(actorId, action, entityType, entityId, metadata = {}) {
  if (!actorId || !UUID_RE.test(String(entityId || ''))) return;
  try {
    await pool.query(
      `INSERT INTO audit_log (actor_id, action, entity_type, entity_id, metadata)
       VALUES ($1, $2, $3, $4, $5::jsonb)`,
      [actorId, action, entityType, entityId, JSON.stringify(metadata)]
    );
  } catch (_) {}
}

async function listRatings(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT r.*,
              rater.full_name AS rater_name, rater.email AS rater_email,
              ratee.full_name AS ratee_name, ratee.email AS ratee_email,
              c.status AS contract_status, c.monthly_rent,
              l.brand, l.model, l.imei
       FROM ratings r
       JOIN users rater ON rater.id = r.rater_id
       JOIN users ratee ON ratee.id = r.ratee_id
       LEFT JOIN contracts c ON c.id = r.contract_id
       LEFT JOIN listings l ON l.id = c.listing_id
       ORDER BY r.created_at DESC`
    );
    const distribution = { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 };
    let total = 0;
    for (const row of rows) {
      const value = Number(row.rating || 0);
      if (value >= 1 && value <= 5) distribution[value] += 1;
      total += value;
    }
    return res.json({
      ratings: rows,
      summary: {
        total: rows.length,
        average: rows.length ? Math.round((total / rows.length) * 10) / 10 : 0,
        distribution,
      },
    });
  } catch (_) {
    return res.json({ ratings: [], summary: { total: 0, average: 0, distribution: { 1: 0, 2: 0, 3: 0, 4: 0, 5: 0 } } });
  }
}

async function deleteRating(req, res) {
  try {
    const { rows } = await pool.query('DELETE FROM ratings WHERE id = $1 RETURNING id, contract_id, ratee_id', [req.params.id]);
    if (!rows.length) return res.status(404).json({ error: 'Rating not found' });
    await writeAudit(req.user.id, 'rating.deleted', 'rating', rows[0].id, { ratee_id: rows[0].ratee_id });
    return res.json({ success: true, message: 'Review removed from public profile' });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to remove review', details: err.message });
  }
}

async function listReferrals(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT r.*,
              ref.full_name AS referrer_name, ref.email AS referrer_email, ref.phone AS referrer_phone,
              rf.full_name AS referee_name, rf.email AS referee_email
       FROM referrals r
       JOIN users ref ON ref.id = r.referrer_id
       LEFT JOIN users rf ON rf.id = r.referee_id
       ORDER BY r.created_at DESC`
    );
    const summary = {
      total: rows.length,
      pending: rows.filter((r) => r.status === 'pending').length,
      completed: rows.filter((r) => ['completed', 'rewarded', 'paid'].includes(r.status)).length,
      reward_liability: rows
        .filter((r) => !['completed', 'rewarded', 'paid', 'cancelled'].includes(r.status))
        .reduce((sum, r) => sum + Number(r.reward_amount || 0), 0),
    };
    return res.json({ referrals: rows, summary });
  } catch (_) {
    return res.json({ referrals: [], summary: { total: 0, pending: 0, completed: 0, reward_liability: 0 } });
  }
}

async function updateReferral(req, res) {
  const allowed = ['pending', 'completed', 'rewarded', 'cancelled'];
  const status = String(req.body.status || '').toLowerCase();
  if (!allowed.includes(status)) {
    return res.status(400).json({ error: `Status must be one of: ${allowed.join(', ')}` });
  }
  try {
    const { rows } = await pool.query(
      `UPDATE referrals SET status = $1 WHERE id = $2 RETURNING *`,
      [status, req.params.id]
    );
    if (!rows.length) return res.status(404).json({ error: 'Referral not found' });
    await writeAudit(req.user.id, 'referral.status_changed', 'referral', rows[0].id, { status });
    return res.json(rows[0]);
  } catch (err) {
    return res.status(500).json({ error: 'Failed to update referral', details: err.message });
  }
}

async function listInsurance(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT i.*, c.status AS contract_status, c.monthly_rent,
              l.brand, l.model, l.imei,
              renter.full_name AS renter_name, renter.email AS renter_email,
              lender.full_name AS lender_name, lender.email AS lender_email
       FROM insurance_policies i
       JOIN contracts c ON c.id = i.contract_id
       JOIN listings l ON l.id = c.listing_id
       JOIN users renter ON renter.id = i.renter_id
       JOIN users lender ON lender.id = i.lender_id
       ORDER BY i.created_at DESC`
    );
    const summary = {
      total: rows.length,
      active: rows.filter((r) => r.status === 'active').length,
      coverage: rows.filter((r) => r.status === 'active').reduce((sum, r) => sum + Number(r.coverage_amount || 0), 0),
      premium: rows.filter((r) => r.status === 'active').reduce((sum, r) => sum + Number(r.premium_amount || 0), 0),
    };
    return res.json({ policies: rows, summary });
  } catch (_) {
    return res.json({ policies: [], summary: { total: 0, active: 0, coverage: 0, premium: 0 } });
  }
}

async function updateInsurance(req, res) {
  const allowed = ['active', 'cancelled', 'claimed', 'expired'];
  const status = String(req.body.status || '').toLowerCase();
  if (!allowed.includes(status)) {
    return res.status(400).json({ error: `Status must be one of: ${allowed.join(', ')}` });
  }
  try {
    const { rows } = await pool.query(
      `UPDATE insurance_policies SET status = $1 WHERE id = $2 RETURNING *`,
      [status, req.params.id]
    );
    if (!rows.length) return res.status(404).json({ error: 'Insurance policy not found' });
    await writeAudit(req.user.id, 'insurance.status_changed', 'insurance_policy', rows[0].id, { status });
    return res.json(rows[0]);
  } catch (err) {
    return res.status(500).json({ error: 'Failed to update policy', details: err.message });
  }
}

async function listAuditLogs(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT a.*, u.full_name AS actor_name, u.email AS actor_email, u.admin_role AS actor_role
       FROM audit_log a
       LEFT JOIN users u ON u.id = a.actor_id
       ORDER BY a.created_at DESC
       LIMIT 250`
    );
    return res.json(rows);
  } catch (_) {
    return res.json([]);
  }
}

async function listNotifications(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT n.*, u.full_name AS user_name, u.email AS user_email
       FROM notifications n
       JOIN users u ON u.id = n.user_id
       ORDER BY n.created_at DESC
       LIMIT 200`
    );
    return res.json(rows);
  } catch (_) {
    return res.json([]);
  }
}

async function listNotificationAudience(req, res) {
  try {
    const { rows } = await pool.query(
      `SELECT city, area, COUNT(*)::int AS users
       FROM (
         SELECT COALESCE(NULLIF(TRIM(u.city), ''), pl.city) AS city,
                NULLIF(TRIM(u.area), '') AS area
         FROM users u
         LEFT JOIN LATERAL (
           SELECT NULLIF(TRIM(l.city), '') AS city
           FROM listings l
           WHERE l.lender_id = u.id AND NULLIF(TRIM(l.city), '') IS NOT NULL
           ORDER BY l.created_at DESC
           LIMIT 1
         ) pl ON TRUE
         WHERE u.is_admin IS NOT TRUE
       ) geo
       GROUP BY city, area
       ORDER BY city NULLS LAST, area NULLS LAST`
    );

    const cityMap = new Map();
    let totalUsers = 0;
    let unspecifiedUsers = 0;

    for (const row of rows) {
      const count = Number(row.users || 0);
      totalUsers += count;
      if (!row.city) {
        unspecifiedUsers += count;
        continue;
      }
      const city = String(row.city).trim();
      if (!city) {
        unspecifiedUsers += count;
        continue;
      }
      if (!cityMap.has(city)) {
        cityMap.set(city, { city, users: 0, areas: new Map() });
      }
      const entry = cityMap.get(city);
      entry.users += count;
      if (row.area) {
        const area = String(row.area).trim();
        entry.areas.set(area, (entry.areas.get(area) || 0) + count);
      }
    }

    const cities = Array.from(cityMap.values())
      .map((entry) => ({
        city: entry.city,
        users: entry.users,
        areas: Array.from(entry.areas.entries())
          .map(([area, users]) => ({ area, users }))
          .sort((a, b) => b.users - a.users || a.area.localeCompare(b.area)),
      }))
      .sort((a, b) => b.users - a.users || a.city.localeCompare(b.city));

    return res.json({ total_users: totalUsers, unspecified_users: unspecifiedUsers, cities });
  } catch (_) {
    return res.json({ total_users: 0, unspecified_users: 0, cities: [] });
  }
}

async function broadcastNotification(req, res) {
  const { target = 'all', userId, title, message, category = 'system' } = req.body || {};
  const audience = String(target || 'all').toLowerCase();
  if (!['all', 'city', 'area', 'user'].includes(audience)) {
    return res.status(400).json({ error: 'Target must be one of: all, city, area, user' });
  }
  if (!title || !String(title).trim() || !message || !String(message).trim()) {
    return res.status(400).json({ error: 'Title and message are required' });
  }

  const safeTitle = String(title).trim().slice(0, 255);
  const safeMessage = String(message).trim();
  const safeType = String(category).trim().slice(0, 50) || 'system';
  const targetCity = audience === 'city' || audience === 'area'
    ? String(req.body.city || '').trim().slice(0, 120)
    : null;
  const targetArea = audience === 'area'
    ? String(req.body.area || '').trim().slice(0, 120)
    : null;

  if (audience === 'city' && !targetCity) {
    return res.status(400).json({ error: 'city is required for city notifications' });
  }
  if (audience === 'area' && (!targetCity || !targetArea)) {
    return res.status(400).json({ error: 'city and area are required for area notifications' });
  }

  try {
    if (audience === 'user') {
      if (!userId) return res.status(400).json({ error: 'userId is required for single-user notifications' });
      await notify(userId, safeTitle, safeMessage, safeType);
      await writeAudit(req.user.id, 'notification.sent', 'user', userId, { title: safeTitle, type: safeType });
      return res.json({ success: true, recipientCount: 1, message: 'Notification delivered to user' });
    }

    const { rows } = await pool.query(
      `WITH recipients AS (
         SELECT DISTINCT u.id
         FROM users u
         LEFT JOIN LATERAL (
           SELECT NULLIF(TRIM(l.city), '') AS city
           FROM listings l
           WHERE l.lender_id = u.id AND NULLIF(TRIM(l.city), '') IS NOT NULL
           ORDER BY l.created_at DESC
           LIMIT 1
         ) pl ON TRUE
         WHERE u.is_admin IS NOT TRUE
           AND ($1::text IS NULL OR LOWER(TRIM(COALESCE(NULLIF(TRIM(u.city), ''), pl.city))) = LOWER(TRIM($1)))
           AND ($2::text IS NULL OR LOWER(TRIM(COALESCE(u.area, ''))) = LOWER(TRIM($2)))
       )
       INSERT INTO notifications (user_id, title, body, type)
       SELECT id, $3, $4, $5 FROM recipients
       RETURNING id`,
      [targetCity, targetArea, safeTitle, safeMessage, safeType]
    );

    if (!rows.length) {
      return res.status(404).json({ error: 'No customers found for the selected audience' });
    }

    await writeAudit(req.user.id, 'notification.broadcast', 'notification_broadcast', req.user.id, {
      title: safeTitle,
      type: safeType,
      target: audience,
      city: targetCity,
      area: targetArea,
      recipients: rows.length,
    });

    const destination = audience === 'area'
      ? `${targetArea}, ${targetCity}`
      : audience === 'city'
        ? targetCity
        : 'across the app';

    return res.json({
      success: true,
      recipientCount: rows.length,
      message: `Broadcast delivered to ${rows.length} user${rows.length === 1 ? '' : 's'} ${destination === 'across the app' ? destination : `in ${destination}`}`,
    });
  } catch (err) {
    return res.status(500).json({ error: 'Failed to send notification', details: err.message });
  }
}

module.exports = {
  listRatings,
  deleteRating,
  listReferrals,
  updateReferral,
  listInsurance,
  updateInsurance,
  listAuditLogs,
  listNotifications,
  listNotificationAudience,
  broadcastNotification,
};
