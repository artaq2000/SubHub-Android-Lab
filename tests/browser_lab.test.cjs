const fs=require('node:fs'),assert=require('node:assert/strict'),vm=require('node:vm');
const script=fs.readFileSync('app/src/main/assets/browser_lab_inspect.js','utf8');
const el=(text,opts={})=>({innerText:text,closest:()=>opts.menu?{}:null,getBoundingClientRect:()=>({width:opts.hidden?0:100,height:30}),getAttribute:()=>null,hasAttribute:k=>k==='data-server'&&!!opts.explicit});
const menu=['TV Shows','New','Trending','Genres','Countries','My List'].map(t=>el(t,{menu:true}));
const buttons=[...menu,el('PLAY NOW'),el('Watch now'),el('VIP server Recommended'),el('2 Server 2 sample'),el('Server 3 sample'),el('Server 4 hidden',{hidden:true}),el('Known',{explicit:true}),el('Known',{explicit:true}),el('Not working?')];
const run=(els,pathname='/watch/sample')=>JSON.parse(JSON.stringify(vm.runInNewContext(script,{location:{pathname},document:{querySelectorAll:()=>els},getComputedStyle:()=>({visibility:'visible',display:'block'})})));
assert.deepEqual(run(menu),[]);
assert.deepEqual(run(buttons),['VIP server','2 · sample','Server 3 sample','Known']);
assert(!/\.click\s*\(|fetch\s*\(|XMLHttpRequest|\.src\b|\.href\b/.test(script));
console.log('Browser lab read-only control checks passed');

assert.deepEqual(run(buttons,'/movie'),[]);
assert.deepEqual(run(buttons,'/'),[]);
const snap=fs.readFileSync('app/src/main/assets/browser_lab_status.js','utf8');
const video=(props)=>({...el(''),readyState:4,paused:false,ended:false,error:null,...props});
const state=pathname=>JSON.parse(JSON.stringify(vm.runInNewContext(snap,{location:{pathname},document:{readyState:'complete',querySelectorAll:s=>s==='video'?[video({}),video({paused:true}),video({readyState:1}),video({error:{}}),video({ended:true})]:[el('')]},getComputedStyle:()=>({visibility:'visible',display:'block'})})));
assert.equal(state('/movie').kind,'catalog');
assert.equal(state('/watch/sample').kind,'detail');
assert.deepEqual(state('/watch/sample').media,{total:5,active:1,paused:1,loading:1,error:1,ended:1});
assert.equal(state('/watch/sample').frames,1);
assert(!/\.click\s*\(|fetch\s*\(|XMLHttpRequest|\.src\b|\.href\b|setInterval/.test(snap));
console.log('Playback diagnostic checks passed');

assert.equal(state('/watch/movie/1300968').kind,'detail');
assert.equal(state('/watch/tv/123/1/2').kind,'detail');
assert.deepEqual(run(buttons,'/watch/movie/1300968'),run(buttons));
assert.deepEqual(run(buttons,'/movie'),[]);
