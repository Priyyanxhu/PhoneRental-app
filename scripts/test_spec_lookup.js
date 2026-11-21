const https = require('https');

function normalizeKey(text) {
  return text.toLowerCase().replace(/[^a-z0-9]/g, '');
}

https.get('https://phonerent-api.onrender.com/api/v1/catalog/phones?limit=500', res => {
  let data = '';
  res.on('data', chunk => data += chunk);
  res.on('end', () => {
    const list = JSON.parse(data);
    
    // Simulate registerDynamicSpecs
    const dynamicCatalogSpecs = {};

    for (const obj of list) {
      const id = obj.id || '';
      const brand = (obj.brand || '').trim();
      const model = (obj.model || '').trim();
      const displayName = (obj.display_name || `${brand} ${model}`).trim();

      const specsObj = obj.specs;
      const ramList = obj.ramOptions || (specsObj && specsObj.ramOptions) || [];
      const storageList = obj.storageOptions || (specsObj && specsObj.storageOptions) || [];
      const colorList = obj.colorOptions || (specsObj && specsObj.colorOptions) || [];

      const dailyRent = obj.basePricePerDay || (specsObj && specsObj.basePricePerDay) || 99;
      const monthlyRent = obj.baseMonthlyRent || (specsObj && specsObj.baseMonthlyRent) || (dailyRent * 30);
      const securityDeposit = obj.securityDeposit || (specsObj && specsObj.securityDeposit) || (dailyRent * 60);

      const specsConfig = {
        ramOptions: ramList.length ? ramList : ['8 GB', '12 GB'],
        storageOptions: storageList.length ? storageList : ['128 GB', '256 GB'],
        colorOptions: colorList.length ? colorList : ['Default Color'],
        baseMonthlyRent: monthlyRent,
        baseDailyRent: dailyRent,
        securityDeposit: securityDeposit
      };

      const b = brand.trim();
      const m = model.trim();
      const mNoBrand = m.replace(new RegExp(`^${b}\\s*`, 'i'), '').trim();
      const mNoGen = mNoBrand.replace(/\b(5g|4g|lte)\b/gi, '').trim();

      const keys = new Set();
      keys.add(normalizeKey(`${b}_${m}`));
      keys.add(normalizeKey(m));
      keys.add(normalizeKey(`${b} ${m}`));
      if (displayName) keys.add(normalizeKey(displayName));
      if (mNoBrand) {
        keys.add(normalizeKey(mNoBrand));
        keys.add(normalizeKey(`${b}_${mNoBrand}`));
        keys.add(normalizeKey(`${b} ${mNoBrand}`));
      }
      if (mNoGen) {
        keys.add(normalizeKey(mNoGen));
        keys.add(normalizeKey(`${b}_${mNoGen}`));
        keys.add(normalizeKey(`${b} ${mNoGen}`));
      }

      for (const k of keys) {
        if (k) dynamicCatalogSpecs[k] = specsConfig;
      }
    }

    console.log('Total registered dynamic spec keys:', Object.keys(dynamicCatalogSpecs).length);

    // Test queries
    const testQueries = [
      { brand: 'Vivo', model: 'Vivo T5' },
      { brand: 'Vivo', model: 'Vivo S2' },
      { brand: 'Vivo', model: 'Vivo S2 FE' },
      { brand: 'Vivo', model: 'Vivo T3 Ultra' },
      { brand: 'Vivo', model: 'Vivo T5 Pro 5G' },
      { brand: 'Xiaomi', model: 'Xiaomi 17' },
      { brand: 'OnePlus', model: 'OnePlus 11R' },
      { brand: 'Samsung', model: 'Samsung Galaxy A27' },
      { brand: 'Samsung', model: 'Samsung Galaxy A27 5G' },
    ];

    function getSpecs(brand, model) {
      const b = brand.trim();
      const m = model.trim();
      const mNoBrand = m.replace(new RegExp(`^${b}\\s*`, 'i'), '').trim();
      const mNoGen = mNoBrand.replace(/\b(5g|4g|lte)\b/gi, '').trim();

      const candidates = [
        normalizeKey(`${b}_${m}`),
        normalizeKey(m),
        normalizeKey(`${b} ${m}`),
        normalizeKey(mNoBrand),
        normalizeKey(`${b}_${mNoBrand}`),
        normalizeKey(`${b} ${mNoBrand}`),
        normalizeKey(mNoGen),
        normalizeKey(`${b}_${mNoGen}`),
        normalizeKey(`${b} ${mNoGen}`)
      ];

      for (const k of candidates) {
        if (dynamicCatalogSpecs[k]) return { matchKey: k, specs: dynamicCatalogSpecs[k] };
      }
      return null;
    }

    console.log('\n--- SPEC LOOKUP TESTS ---');
    for (const q of testQueries) {
      const res = getSpecs(q.brand, q.model);
      if (res) {
        console.log(`MATCH for ${q.brand} ${q.model}:`, 'Rent:', res.specs.baseMonthlyRent, 'Deposit:', res.specs.securityDeposit, 'RAM:', res.specs.ramOptions, 'Storage:', res.specs.storageOptions, 'Colors:', res.specs.colorOptions);
      } else {
        console.log(`NO MATCH for ${q.brand} ${q.model}`);
      }
    }
  });
});
