(function(){
  // Snapshot of the top document only; no resource URLs, headers, or requests.
  var path=String(location.pathname||'/').toLowerCase().replace(/\/+$/,'')||'/';
  var catalog=/^\/(?:movie|movies|tv|tv-series|search|genre|genres|country|countries|trending|home)(?:\/.*)?$/.test(path);
  var detail=/^\/(?:watch\/[^/]+(?:\/[^/]+)*|(?:movie|tv)\/[^/]+)$/.test(path);
  if(detail)catalog=false;
  var kind=path==='/'||catalog?'catalog':detail?'detail':'unknown';
  var visible=function(e){var r=e.getBoundingClientRect(),s=getComputedStyle(e);return r.width>0&&r.height>0&&s.display!=='none'&&s.visibility!=='hidden';};
  var videos=Array.from(document.querySelectorAll('video')).filter(visible);
  var frames=Array.from(document.querySelectorAll('iframe')).filter(visible);
  var counts={total:videos.length,active:0,paused:0,loading:0,error:0,ended:0};
  videos.forEach(function(v){
    if(v.error){counts.error++;return;}
    if(v.ended){counts.ended++;return;}
    if(v.readyState<3){counts.loading++;return;}
    if(v.paused){counts.paused++;return;}
    counts.active++;
  });
  return {kind:kind,ready:document.readyState,frames:frames.length,media:counts};
})()