/**
 * Resolve the public base URL of the backend API for image and asset URLs.
 */
function getBaseUrl(req = null) {
  if (process.env.BASE_URL) return process.env.BASE_URL.replace(/\/+$/, '');
  if (process.env.RENDER_EXTERNAL_URL) return process.env.RENDER_EXTERNAL_URL.replace(/\/+$/, '');
  if (process.env.VERCEL_PROJECT_PRODUCTION_URL) return `https://${process.env.VERCEL_PROJECT_PRODUCTION_URL}`;
  if (process.env.VERCEL_URL) return `https://${process.env.VERCEL_URL}`;
  if (req && typeof req.get === 'function' && req.get('host')) {
    return `${req.protocol || 'https'}://${req.get('host')}`;
  }
  return process.env.NODE_ENV === 'production'
    ? 'https://project-01-phone.onrender.com'
    : 'http://localhost:4000';
}

function getFullImageUrl(img, req = null) {
  if (!img) return null;
  if (img.startsWith('http')) return img;
  return `${getBaseUrl(req)}${img.startsWith('/') ? img : `/${img}`}`;
}

module.exports = { getBaseUrl, getFullImageUrl };
