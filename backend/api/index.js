const app = require('../src/index');

module.exports = async (req, res) => {
  if (typeof app.ensureReady === 'function') {
    await app.ensureReady();
  }
  return app(req, res);
};
