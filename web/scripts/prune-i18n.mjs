// 一次性脚本：移除首页改版后不再使用的推销类 i18n 键。
// 保留 enterprise.categories.*（分类浏览器仍在用）。
import { readFileSync, writeFileSync } from 'node:fs';

const KEEP_ENTERPRISE = new Set(['categories']);
const SUBTITLE = {
  zh: '公司内部 Skill 共享与安装',
  en: 'Internal skill sharing and installation',
};

for (const lang of ['zh', 'en']) {
  const path = new URL(`../src/i18n/locales/${lang}.json`, import.meta.url);
  const json = JSON.parse(readFileSync(path, 'utf8'));

  if (json.enterprise) {
    for (const key of Object.keys(json.enterprise)) {
      if (!KEEP_ENTERPRISE.has(key)) delete json.enterprise[key];
    }
  }

  if (json.home) json.home.subtitle = SUBTITLE[lang];

  writeFileSync(path, `${JSON.stringify(json, null, 2)}\n`);
  console.log(`${lang}: enterprise keys ->`, Object.keys(json.enterprise ?? {}));
}
