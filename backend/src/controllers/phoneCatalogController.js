const { pool } = require('../config/db');
const { searchPhones, getPhoneById } = require('../services/phoneCatalogService');

async function searchPhonesCtrl(req, res) {
  const { q, brand, limit, offset } = req.query;
  const rows = await searchPhones({ q, brand, limit: parseInt(limit) || 20, offset: parseInt(offset) || 0 });
  res.json(rows);
}

async function getPhoneCtrl(req, res) {
  const phone = await getPhoneById(req.params.id);
  if (!phone) return res.status(404).json({ error: 'Phone model not found' });
  res.json(phone);
}

module.exports = { searchPhones: searchPhonesCtrl, getPhone: getPhoneCtrl };
