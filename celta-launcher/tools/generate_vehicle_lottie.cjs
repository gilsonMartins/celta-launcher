// Generates Lottie compositions from the project's approved scene assets.
const fs = require('fs');
const path = require('path');
const root = path.resolve(__dirname, '..');
const assets = path.join(root, 'app/src/main/assets/vehicle_lottie');
fs.mkdirSync(assets, { recursive: true });
for (const name of ['scene_manha', 'scene_tarde', 'scene_noite', 'scene_tree']) {
  fs.copyFileSync(path.join(root, 'app/src/main/res/drawable-nodpi', `${name}.png`), path.join(assets, `${name}.png`));
}
const fixed = value => ({ a: 0, k: value });
const animated = (start, end) => ({ a: 1, k: [
  { t: 0, s: start, e: end, i: { x: [0.667], y: [1] }, o: { x: [0.333], y: [0] } },
  { t: 72, s: end }
] });
const transform = (position, scale, opacity = fixed(100), anchor = [0, 0, 0]) => ({
  o: opacity, r: fixed(0), p: position, a: fixed(anchor), s: scale
});
const travel = (start, from, to) => ({ a: 1, k: [
  { t: start, s: from, e: to, i: { x: [0.55], y: [1] }, o: { x: [0.45], y: [0] } },
  { t: start + 72, s: to }
] });
const fade = (start, peak) => ({ a: 1, k: [
  { t: start, s: [0], e: [peak] },
  { t: start + 16, s: [peak], e: [peak] },
  { t: start + 48, s: [peak], e: [0] },
  { t: start + 72, s: [0] }
] });
const tree = (ind, side, start, opacity) => ({
  ddd: 0, ind, ty: 2, nm: `Árvore ${side} ${start}`, refId: 'tree', sr: 1,
  ks: transform(travel(start, [836 + side * 245, 500, 0], [836 + side * 1000, 720, 0]),
    travel(start, [5, 5, 100], [22, 22, 100]), fade(start, opacity),
    [639, 1190, 0]), ao: 0, ip: 0, op: 144, st: 0, bm: 0
});
for (const period of ['manha', 'tarde', 'noite']) {
  const road = start => ({ ddd: 0, ind: 20 + start, ty: 4, nm: `Faixa ${start}`, sr: 1,
    ks: transform(travel(start, [836, 765, 0], [836, 970, 0]), travel(start, [65, 65, 100], [120, 170, 100]), fade(start, 42)),
    shapes: [{ ty: 'rc', d: 1, s: fixed([7, 18]), p: fixed([0, 0]), r: fixed(1), nm: 'Faixa' },
      { ty: 'fl', c: fixed([1, 1, 1, 1]), o: fixed(100), r: 1, nm: 'Branco' }],
    ao: 0, ip: 0, op: 144, st: 0, bm: 0 });
  const layer = { ddd: 0, ind: 3, ty: 2, nm: 'Cena e Celta', refId: 'scene', sr: 1,
    ks: transform(fixed([0, 0, 0]), fixed([100, 100, 100])), ao: 0, ip: 0, op: 144, st: 0, bm: 0 };
  const opacity = period === 'noite' ? 23 : period === 'tarde' ? 38 : 45;
  const movingTrees = [-36, 36, 108].flatMap((start, i) => [-1, 1].map((side, j) => tree(5 + i * 2 + j, side, start, opacity)));
  const composition = { v: '5.7.4', fr: 30, ip: 0, op: 144, w: 1672, h: 941, nm: `Celta ${period}`,
    ddd: 0, assets: [
      { id: 'scene', w: 1672, h: 941, u: 'vehicle_lottie/', p: `scene_${period}.png`, e: 0 },
      { id: 'tree', w: 1278, h: 1230, u: 'vehicle_lottie/', p: 'scene_tree.png', e: 0 }
    ], layers: [...movingTrees, ...[-36, 36, 108].map(road), layer], markers: [] };
  fs.writeFileSync(path.join(assets, `${period}.json`), JSON.stringify(composition));
}
