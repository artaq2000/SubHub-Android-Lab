(function(){
  var out=[], seen=new Set();
  var path=String(location.pathname||'/').toLowerCase().replace(/\/+$/,'')||'/';
  var detail=/^\/(?:watch\/[^/]+(?:\/[^/]+)*|(?:movie|tv)\/[^/]+)$/.test(path);
  if(path==='/'||(!detail&&/^\/(?:movie|movies|tv|tv-series|search|genre|genres|country|countries|trending|home)(?:\/.*)?$/.test(path)))return out;
  document.querySelectorAll('button,[role=button],[data-server]').forEach(function(e){
    if(e.closest('nav,header,footer,[role=navigation],[role=menu]'))return;
    var r=e.getBoundingClientRect(),s=getComputedStyle(e);
    if(!r.width||!r.height||s.visibility==='hidden'||s.display==='none')return;
    var t=String(e.innerText||e.getAttribute('aria-label')||'').replace(/\s+/g,' ').trim();
    if(!t||t.length>120||(!e.hasAttribute('data-server')&&!/^(?:\d{1,3}\s+)?(?:server\s+\d{1,3}\b|vip server\b)/i.test(t)))return;
    t=t.replace(/^(\d{1,3})\s+Server\s+\1\s+/i,'$1 · ').replace(/^(VIP server)\b.*$/i,'$1');
    if(!seen.has(t)&&out.length<50){seen.add(t);out.push(t);}
  });
  return out;
})()