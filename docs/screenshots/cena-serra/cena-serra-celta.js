// Arte da prévia, desenhada no espaço de 624 × 489 do painel.
(() => {
  const canvas = document.querySelector('#scene');
  const ctx = canvas.getContext('2d');
  const W = canvas.width, H = canvas.height, horizon = 205;
  const params = new URLSearchParams(location.search);
  if (params.has('painel')) document.documentElement.classList.add('no-painel');
  const treeSheet = loadPlantSheet('./cena-serra-arvores.png', 200, 220, 208, 3, 38);
  const fieldSheet = loadPlantSheet('./cena-serra-vegetacao.png', 160, 88, 78, 4, 47);

  function loadPlantSheet(file, width, height, rootY, count, shadowRadius) {
    const image = new Image();
    image.decoding = 'async';
    image.src = file;
    return {image, width, height, rootY, count, shadowRadius};
  }

  const themes = {
    manha: {
      sky: ['#438fa9', '#a3d3ce', '#ffe4b0'], light: '#fff3bf', halo: '#ffdc80',
      ridge: ['#a4bcc1','#789eab','#507e89','#39696d'], meadow: ['#86a780','#4a795f','#30584f'],
      leaf: ['#275849','#40745b','#7c9b69'], asphalt: ['#758784','#42545c','#293b45'],
      cloud: '#fff4d8', glint: '#ffdc99', metal: ['#e6f1e8','#97b6b6','#607f8b','#364e58']
    },
    tarde: {
      sky: ['#73799d','#efaf8e','#ffdaa0'], light: '#ffedac', halo: '#ffc16a',
      ridge: ['#c79993','#a08188','#776d7d','#565b6c'], meadow: ['#ad9969','#837953','#5d644e'],
      leaf: ['#454f47','#687155','#a3905f'], asphalt: ['#99877e','#605d64','#3b414d'],
      cloud: '#ffe0bb', glint: '#ffd189', metal: ['#fff0d5','#baafaf','#847f8a','#4e5464']
    },
    noite: {
      sky: ['#101b38','#344264','#778199'], light: '#f1eacb', halo: '#c9daea',
      ridge: ['#596987','#425675','#304663','#263a51'], meadow: ['#3d5356','#2c4547','#1d3238'],
      leaf: ['#172c37','#29444b','#476265'], asphalt: ['#535f70','#354358','#222d40'],
      cloud: '#9eacca', glint: '#d7d0a6', metal: ['#c0d4de','#8da3b3','#576e84','#324253']
    }
  };
  let period = Object.hasOwn(themes, params.get('period')) ? params.get('period') : 'noite';
  const travelPerSecond = 0.095;
  const resumeDuration = 0.32;
  let moving = true, phase = 0, resumeElapsed = resumeDuration, last = null;
  let transition = null, animal = null, nextAnimal = 4;
  function surface(w, h, draw) {
    const buffer = document.createElement('canvas');
    buffer.width = w; buffer.height = h;
    draw(buffer.getContext('2d'));
    return buffer;
  }
  const blendScene = surface(W, H, () => {});
  const blendContext = blendScene.getContext('2d');
  ctx.imageSmoothingQuality = 'medium';
  blendContext.imageSmoothingQuality = 'medium';
  const paths = new Map();
  function path(d) {
    if (!paths.has(d)) paths.set(d, new Path2D(d));
    return paths.get(d);
  }
  function fill(c, d, color) { c.fillStyle = color; c.fill(path(d)); }
  function stroke(c, d, color, width = 1) {
    c.strokeStyle = color; c.lineWidth = width; c.stroke(path(d));
  }
  function oval(c, x, y, rx, ry, color) {
    c.beginPath(); c.ellipse(x,y,rx,ry,0,0,Math.PI*2); c.fillStyle = color; c.fill();
  }
  function gradient(c, x1, y1, x2, y2, stops) {
    const g = c.createLinearGradient(x1,y1,x2,y2);
    stops.forEach(([offset,color]) => g.addColorStop(offset,color));
    return g;
  }
  function ribbon(c, left, right, color) {
    c.beginPath();
    [...left, ...right.slice().reverse()].forEach(([x,y],i) => i ? c.lineTo(x,y) : c.moveTo(x,y));
    c.closePath(); c.fillStyle = color; c.fill();
  }
  // Cross sections of one road. Markings, verges and plants use the same coordinates.
  function roadAt(depth) {
    return {x: W/2, y: horizon + depth*(H-horizon), half: 2 + 291*depth};
  }
  const roadSections = [roadAt(0), roadAt(1)];
  const [farRoad, nearRoad] = roadSections;
  const roadOutline = new Path2D();
  roadOutline.moveTo(farRoad.x - farRoad.half, farRoad.y);
  roadOutline.lineTo(nearRoad.x - nearRoad.half, nearRoad.y);
  roadOutline.lineTo(nearRoad.x + nearRoad.half, nearRoad.y);
  roadOutline.lineTo(farRoad.x + farRoad.half, farRoad.y);
  roadOutline.closePath();
  function projectDepth(progress) {
    // Depth 1 is the bottom of the frame. Continue beyond it to clear the tallest trees.
    const farPlane = 0.43;
    return 1.65 * farPlane * progress / (1 + farPlane - progress);
  }
  function smoothStep(start, end, value) {
    const ratio = Math.max(0, Math.min(1, (value - start) / (end - start)));
    return ratio * ratio * (3 - 2 * ratio);
  }
  function sky(c,t,scenePeriod) {
    c.fillStyle = gradient(c,0,0,0,horizon,[[0,t.sky[0]],[.68,t.sky[1]],[1,t.sky[2]]]);
    c.fillRect(0,0,W,horizon+1);
    const night = scenePeriod==='noite';
    const [x,y,r] = night ? [447,62,20] : scenePeriod==='manha' ? [151,88,23] : [452,114,32];
    const glow = c.createRadialGradient(x,y,r,x,y,r*4.7);
    glow.addColorStop(0,t.halo+'60'); glow.addColorStop(.65,t.halo+'10'); glow.addColorStop(1,t.halo+'00');
    oval(c,x,y,r*4.7,r*4.7,glow);
    if(night) {
      for(let i=0;i<77;i++) {
        const sx=(i*137.27)%W, sy=8+(i*i*9.21)%139;
        oval(c,sx,sy,i%8===0?1:.55,i%8===0?1:.55,'#dde6ffac');
      }
    }
    oval(c,x,y,r,r,t.light);
    if(night) {
      [[-6,-4,5],[-3,2,3],[7,6,3],[4,-12,2]].forEach(([dx,dy,cr])=>oval(c,x+dx,y+dy,cr,cr,'#9fabb138'));
    }
  }
  function landscape(c,t) {
    fill(c,'M0 170 Q30 155 52 158 L93 132 111 133 148 104 168 99 190 118 215 123 250 152 266 151 294 171 352 176 377 159 391 160 430 131 444 132 477 107 486 109 514 90 543 104 571 130 596 133 624 151 V210 H0Z',t.ridge[0]);
    fill(c,'M148 104 L168 99 190 118 215 123 248 150 205 136 186 123 173 122 166 111 154 119 130 127Z',t.sky[2]+'66');
    fill(c,'M477 107 L486 109 514 90 543 104 570 130 539 117 524 104 512 100 505 111 493 116Z',t.sky[2]+'66');
    fill(c,'M0 133 Q25 130 57 143 T110 157 Q140 155 164 164 T211 167 Q259 156 284 169 T345 182 Q375 179 409 166 T463 154 Q488 149 509 138 T556 131 Q586 135 624 122 V210 H0Z',t.ridge[1]);
    fill(c,'M0 141 Q72 141 115 167 T205 179 Q249 171 286 184 T353 193 Q390 191 441 177 T510 165 Q548 159 582 143 L624 137 V210 H0Z',t.ridge[2]);
    fill(c,'M0 162 Q58 167 110 184 T217 190 Q270 187 318 202 Q368 193 399 191 T484 179 Q558 170 624 156 V218 H0Z',t.ridge[3]);
    // Low woodland at the foot of the ridge.
    for(let i=0;i<112;i++) {
      const x=i*5.8, y=205-13*Math.pow(Math.abs(x-340)/330,1.2);
      const s=2.5+(i*7%5);
      oval(c,x,y,s,s*.76,t.ridge[3]);
    }
    c.fillStyle=gradient(c,0,190,0,H,[[0,t.meadow[0]],[.46,t.meadow[1]],[1,t.meadow[2]]]);
    c.fill(path('M0 190 Q96 198 189 200 T339 205 Q473 201 624 189 V489 H0Z'));
    fill(c,'M0 212 Q86 196 176 207 T315 211 Q187 209 112 216 T0 232Z',t.leaf[0]+'26');
    fill(c,'M624 205 Q547 194 476 206 T364 210 Q451 212 522 207 T624 218Z',t.leaf[0]+'30');
    const left=[],right=[],leftVerge=[],rightVerge=[];
    roadSections.forEach(({x,y,half}, index) => {
      const verge = .6 + 6*index;
      left.push([x-half,y]); right.push([x+half,y]);
      leftVerge.push([x-half-verge,y]); rightVerge.push([x+half+verge,y]);
    });
    ribbon(c,leftVerge,rightVerge,t.meadow[0]);
    c.fillStyle = gradient(c,0,horizon,0,H,[[0,t.asphalt[0]],[.35,t.asphalt[1]],[1,t.asphalt[2]]]);
    c.fill(roadOutline);
    ribbon(c,left,left.map(([x,y],i)=>[x+.3+i*2.8,y]),t.sky[2]+'70');
    ribbon(c,right.map(([x,y],i)=>[x-.3-i*2.8,y]),right,t.sky[2]+'70');
  }
  function cloud(c,x,y,s,alpha,t) {
    c.save(); c.translate(x,y); c.scale(s,s); c.globalAlpha=alpha;
    fill(c,'M-64 3 Q-52 1 -38 1 Q-34 -3 -25 -2 Q-20 -9 -9 -6 Q-2 -15 9 -9 Q17 -9 22 -4 Q32 -6 38 -1 L65 2 Q41 5 6 4 Q-33 6 -64 3Z',t.cloud);
    c.restore();
  }
  const plantLighting = {
    manha: {filter: 'brightness(.93) saturate(.8)', tint: '#386e5566'},
    tarde: {filter: 'brightness(.98) saturate(.83)', tint: '#92784e35'},
    noite: {filter: 'brightness(.66) saturate(.52)', tint: '#28445080'}
  };
  function plantSprites(sheet, t, scenePeriod) {
    const {image, width, height, rootY, count, shadowRadius} = sheet;
    if (!image.complete || image.naturalWidth !== width * count || image.naturalHeight !== height) {
      return null;
    }
    const {filter, tint} = plantLighting[scenePeriod];
    return Array.from({length: count}, (_, variant) => surface(width, height, c => {
      c.filter = filter;
      c.drawImage(image, variant * width, 0, width, height, 0, 0, width, height);
      c.filter = 'none';
      c.globalCompositeOperation = 'source-atop';
      c.fillStyle = tint;
      c.fillRect(0, 0, width, height);

      // A soft contact shadow keeps each plant on the same ground plane.
      c.globalCompositeOperation = 'destination-over';
      c.translate(width/2, rootY+1);
      c.scale(1, .14);
      const shadow = c.createRadialGradient(0, 0, 2, 0, 0, shadowRadius);
      shadow.addColorStop(0, t.leaf[0]+'70');
      shadow.addColorStop(1, t.leaf[0]+'00');
      oval(c, 0, 0, shadowRadius, shadowRadius, shadow);
    }));
  }
  function carSprite(t, night) {
    return surface(238,164,c=>{
      c.translate(119,77);
      c.lineJoin = 'round';
      c.lineCap = 'round';
      const [high,mid,low,dark] = t.metal;
      const shadow = c.createRadialGradient(0,0,10,0,0,100);
      shadow.addColorStop(0,'#10171dcc');
      shadow.addColorStop(.70,'#10171d66');
      shadow.addColorStop(1,'#10171d00');
      c.save(); c.translate(0,69); c.scale(1.08,.14);
      oval(c,0,0,100,100,shadow); c.restore();

      for (const side of [-1,1]) {
        c.save(); c.scale(side,1);
        fill(c,'M60 41 H83 L82 65 Q81 70 77 70 H65 Q61 69 61 65Z','#1b232b');
        fill(c,'M72 -24 L84 -27 Q92 -28 93 -22 L90 -18 75 -16Z',dark);
        c.restore();
      }
      const body = 'M-87 30 L-84 0 Q-83 -9 -77 -17 L-66 -43 Q-61 -53 -49 -55 Q0 -58 49 -55 Q61 -53 66 -43 L77 -17 Q83 -9 84 0 L87 30 85 51 Q83 58 73 60 Q0 64 -73 60 Q-83 58 -85 51Z';
      fill(c,body,gradient(c,0,-56,0,63,[[0,mid],[.27,low],[.48,mid],[.78,low],[1,dark]]));
      const glass = 'M-65 -14 L-57 -40 Q-54 -48 -46 -49 Q0 -51 46 -49 Q54 -48 57 -40 L65 -14 Q0 -12 -65 -14Z';
      fill(c,glass,gradient(c,0,-51,0,-13,[[0,'#293b46'],[.62,'#475b66'],[1,'#25343d']]));
      c.save(); c.clip(path(glass)); c.globalAlpha=.14;
      fill(c,'M-68 -47 Q-25 -51 6 -42 L69 -36 V-27 Q22 -37 -16 -36 L-68 -33Z',t.sky[1]);
      c.restore();
      stroke(c,'M-55 -52 Q0 -56 55 -52',high+'52',1);
      stroke(c,'M-5 -16 L30 -21','#20313a',1.8);
      stroke(c,'M-69 -13 L-64 24 Q-63 31 -55 32 H55 Q63 31 64 24 L69 -13',dark+'95',.85);
      for (const side of [-1,1]) {
        c.save(); c.scale(side,1);
        fill(c,'M45 -8 L77 -10 Q81 -9 82 -5 L83 3 74 7 46 4Z','#4c3038');
        fill(c,'M48 -6 L76 -8 79 -5 80 0 74 3 48 1Z',night?'#d85c56':'#9f4748');
        stroke(c,'M53 -4 L75 -5',night?'#f39983':'#c1756d',.9);
        c.restore();
      }
      fill(c,'M-23 12 H23 L20 25 H-20Z',dark+'b0');
      c.fillStyle='#b6c0bb'; c.fillRect(-15,15,30,7);
      fill(c,'M-85 40 Q0 46 85 40 L84 51 Q82 58 72 60 Q0 63 -72 60 Q-82 58 -84 51Z',
        gradient(c,0,40,0,62,[[0,low],[.6,dark],[1,'#28343e']]));
      stroke(c,'M-67 49 H-55 M55 49 H67',night?'#9a514f':'#6f3f43',1.8);
      stroke(c,'M-35 56 H35','#1d2932',1.2);
    });
  }
  function headlightSurface() {
    return surface(W,H,c=>{
      // The beam is clipped once to the same road used by the markings.
      c.clip(roadOutline);
      for(const x of [281,350]) {
        c.save(); c.translate(x,288); c.rotate(x<310?.13:-.17); c.scale(.71,1.32);
        const light=c.createRadialGradient(0,0,0,0,0,60);
        light.addColorStop(0,'#ffedb853'); light.addColorStop(.55,'#fbe5a929'); light.addColorStop(1,'#fff0ca00');
        oval(c,0,0,60,60,light);
        c.restore();
      }
    });
  }
  const art = new Map();
  function artwork(scenePeriod) {
    const t = themes[scenePeriod], night = scenePeriod==='noite';
    if (!art.has(scenePeriod)) {
      art.set(scenePeriod,{
        sky:surface(W,horizon+2,c=>sky(c,t,scenePeriod)),
        land:surface(W,H,c=>landscape(c,t)),
        trees:null,
        field:null,
        car:carSprite(t,night),
        beams:night?headlightSurface():null
      });
    }
    const assets = art.get(scenePeriod);
    assets.trees ??= plantSprites(treeSheet, t, scenePeriod);
    assets.field ??= plantSprites(fieldSheet, t, scenePeriod);
    return assets;
  }

  const treeVarieties = [0,1,2,0,2];
  // Grass, shrubs and ferns repeat naturally. Flower patches are sparser.
  const fieldVarieties = [0,2,0,1,2,0,3,1,0,2,1];
  const fieldBands = [
    {count:24, setback:24, spread:104, stature:.75},
    {count:45, setback:112, spread:880, stature:1.04}
  ];
  const roadsidePlants = [];
  for(const side of [-1,1]) {
    const sideIndex = Number(side===1);
    for(let i=0;i<13;i++) {
      const variation = ((i*17+sideIndex*7)%23)/23;
      roadsidePlants.push({
        side, tree:true, variant:treeVarieties[(i+sideIndex*2)%treeVarieties.length],
        offset:(i+sideIndex*.46+variation*.34)/13,
        setback:52+(i*47+sideIndex*29)%110,
        stature:1.24+variation*.32
      });
    }
    fieldBands.forEach((band, bandIndex) => {
      for (let i=0; i<band.count; i++) {
        const seed = i + sideIndex*13 + bandIndex*29;
        const spacing = (seed*17 % 31) / 31;
        const distance = (seed*19 % 37) / 37;
        roadsidePlants.push({
          side, tree:false,
          variant:fieldVarieties[(seed*5) % fieldVarieties.length],
          offset:(i+spacing) / band.count,
          setback:band.setback + distance*band.spread,
          stature:band.stature + (seed*7 % 17)/43
        });
      }
    });
  }
  roadsidePlants.sort((a,b)=>a.offset-b.offset);

  function markings(c,t) {
    const count=12;
    c.fillStyle=t.glint;
    for(let i=0;i<count;i++) {
      const progress=(i/count+phase)%1;
      const depth=projectDepth(progress);
      if(depth>=1) continue;
      const endDepth=projectDepth(Math.min(1,progress+.032));
      const a=roadAt(depth), b=roadAt(endDepth);
      const backWidth=.25+depth*2.75, frontWidth=.25+endDepth*2.75;
      c.globalAlpha=smoothStep(0,.075,depth);
      c.beginPath();
      c.moveTo(a.x-backWidth,a.y); c.lineTo(b.x-frontWidth,b.y);
      c.lineTo(b.x+frontWidth,b.y); c.lineTo(a.x+backWidth,a.y);
      c.closePath(); c.fill();
    }
    c.globalAlpha=1;
  }

  function roadside(c,assets) {
    // Rotate the depth order at the wrap point so far foliage is always drawn first.
    const wrapIndex=roadsidePlants.findIndex(plant=>plant.offset+phase>=1);
    const first=wrapIndex<0?0:wrapIndex;
    for(let i=0;i<roadsidePlants.length;i++) {
      const plant=roadsidePlants[(first+i)%roadsidePlants.length];
      const depth=projectDepth((plant.offset+phase)%1);
      const opacity=smoothStep(.012,.115,depth);
      if(opacity===0) continue;

      const {x:roadX,y,half}=roadAt(depth);
      const x=roadX+plant.side*(half+plant.setback*depth);
      const scale=depth*plant.stature;
      const sprites=plant.tree?assets.trees:assets.field;
      if(!sprites) continue;
      const sprite=sprites[plant.variant];
      const width=sprite.width*scale/2, height=sprite.height*scale/2;
      const top=(plant.tree?treeSheet.rootY:fieldSheet.rootY)*scale/2;
      const left=x-width/2;
      if(left+width<=0 || left>=W || y-top>=H) continue;

      c.globalAlpha=opacity;
      c.drawImage(sprite,left,y-top,width,height);
    }
    c.globalAlpha=1;
  }

  function updateWildlife(seconds) {
    if(seconds>=nextAnimal) {
      const d=.14+Math.random()*.15,road=roadAt(d),side=Math.random()<.5?-1:1;
      animal={x:road.x+side*(road.half+33+Math.random()*27),y:road.y,side,start:seconds};
      nextAnimal=seconds+13+Math.random()*16;
    }
    if(animal && seconds-animal.start>=4) animal=null;
  }
  function drawWildlife(c,seconds,t) {
    if(!animal) return;
    const age=seconds-animal.start;
    c.save(); c.translate(animal.x,animal.y); c.scale(-animal.side*.7,.7);
    c.globalAlpha=Math.min(1,age,4-age);
    fill(c,'M-16 -5 Q-17 -11 -9 -13 Q-2 -15 5 -12 L9 -15 10 -18 12 -17 12 -14 Q18 -14 20 -8 L17 -6 10 -6 9 0 6 0 6 -5 -8 -5 -9 0 -12 0 -12 -5Z',t.leaf[0]);
    stroke(c,'M-11 -11 Q-3 -14 4 -11',t.leaf[2],1.4);
    c.restore();
  }

  const clouds=[[70,66,.82,1],[290,108,1.28,.7],[520,45,.72,.5],[190,30,.54,.55],[420,129,.85,.8],[645,86,.65,.6]];
  function drawScene(c,ms,scenePeriod) {
    const t=themes[scenePeriod], assets=artwork(scenePeriod);
    c.drawImage(assets.sky,0,0);
    clouds.forEach(([origin,y,s,speed])=>cloud(c,(origin+ms*.009*speed)%800-90,y,s,scenePeriod==='noite'?.22:.72,t));
    c.drawImage(assets.land,0,0);
    markings(c,t);
    if(assets.beams) c.drawImage(assets.beams,0,0);
    roadside(c,assets);
    drawWildlife(c,ms/1000,t);
    c.drawImage(assets.car,W/2-assets.car.width/2,265);
  }

  function sceneWeights(ms) {
    if(!transition) return {[period]:1};
    const mix=smoothStep(0,1100,ms-transition.startedAt);
    if(mix===1) {
      transition=null;
      return {[period]:1};
    }
    const weights={};
    for(const [name,weight] of Object.entries(transition.from)) weights[name]=weight*(1-mix);
    weights[period]=(weights[period]??0)+mix;
    return weights;
  }
  function render(ms) {
    const dt=last===null?0:Math.min((ms-last)/1000,.05);
    last=ms;
    if(moving) {
      const previous=resumeElapsed;
      resumeElapsed=Math.min(resumeDuration,resumeElapsed+dt);
      const speed=smoothStep(0,resumeDuration,(previous+resumeElapsed)/2);
      phase=(phase+dt*travelPerSecond*speed)%1;
    }
    updateWildlife(ms/1000);

    // Blend each palette at the current positions to keep the trees moving through the fade.
    let drawnWeight=0;
    for(const [name,weight] of Object.entries(sceneWeights(ms))) {
      if(weight===0) continue;
      if(drawnWeight===0) {
        drawScene(ctx,ms,name);
      } else {
        blendContext.clearRect(0,0,W,H);
        drawScene(blendContext,ms,name);
        ctx.globalAlpha=weight/(drawnWeight+weight);
        ctx.drawImage(blendScene,0,0);
        ctx.globalAlpha=1;
      }
      drawnWeight+=weight;
    }
    requestAnimationFrame(render);
  }
  const motion=document.querySelector('#motion'), times=document.querySelectorAll('[data-time]');
  motion.onclick=()=>{
    moving=!moving;
    if(moving) resumeElapsed=0;
    motion.textContent=moving?'Em movimento':'Parado';
    motion.setAttribute('aria-pressed',String(moving));
  };
  for(const button of times) {
    button.setAttribute('aria-pressed',String(period===button.dataset.time));
    button.onclick=()=>{
      if(period===button.dataset.time)return;
      const now=performance.now();
      transition={from:sceneWeights(now),startedAt:now};
      period=button.dataset.time;
      times.forEach(other=>other.setAttribute('aria-pressed',String(other===button)));
    };
  }
  requestAnimationFrame(render);
})();
