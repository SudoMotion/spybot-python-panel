
var activeRelease = null;

function showToast(msg){
  var t = document.getElementById('toast');
  t.textContent = msg;
  t.classList.add('show');
  setTimeout(function(){ t.classList.remove('show'); }, 2200);
}

function updateUrls(){
  var origin = window.location.origin;
  var permUrl = origin + '/download/latest';
  document.getElementById('text-perm-url').textContent = permUrl;
  
  var qrUrl = 'https://api.qrserver.com/v1/create-qr-code/?size=200x200&margin=4&data=' + encodeURIComponent(permUrl);
  document.getElementById('qr-img').src = qrUrl;
}

function copyPermanentUrl(){
  var text = document.getElementById('text-perm-url').textContent;
  navigator.clipboard.writeText(text).then(function(){
    showToast('Permanent Download URL Copied!');
  });
}

function copySha256(){
  if (activeRelease && activeRelease.sha256_hash){
    navigator.clipboard.writeText(activeRelease.sha256_hash).then(function(){
      showToast('SHA-256 Hash Copied!');
    });
  }
}

function loadLatestRelease(){
  fetch('/api/apk/latest')
    .then(function(res){ return res.json(); })
    .then(function(data){
      if (data.success && data.has_release && data.release){
        activeRelease = data.release;
        var r = data.release;
        
        var btn = document.getElementById('btn-main-download');
        btn.href = '/download/latest';
        document.getElementById('btn-download-text').textContent = 'Download APK v' + r.version_name + ' (' + r.file_size_formatted + ')';
        
        document.getElementById('val-version').textContent = 'v' + r.version_name + ' (Build ' + r.version_code + ')';
        document.getElementById('val-pkg').textContent = r.package_name || 'com.mario.services';
        document.getElementById('val-size').textContent = r.file_size_formatted;
        document.getElementById('val-downloads').textContent = (r.download_count || 0).toLocaleString() + ' Downloads';
        document.getElementById('val-sdk').textContent = r.min_sdk || 'Android 8.0+';
        document.getElementById('val-storage-provider').textContent = (r.storage_provider || 'Cloud').toUpperCase() + ' Storage';
        document.getElementById('val-sha256').textContent = r.sha256_hash;
        
        if (r.changelog) {
          document.getElementById('text-changelog').textContent = r.changelog;
        }
        
        if (r.published_at){
          var dt = new Date(r.published_at);
          document.getElementById('lbl-last-update').textContent = 'UPDATED ' + dt.toLocaleDateString();
        }
      } else {
        var btn = document.getElementById('btn-main-download');
        btn.style.opacity = '0.7';
        btn.onclick = function(e){ e.preventDefault(); alert('No release is published yet. Please visit the Admin Dashboard to upload and publish an APK.'); };
        document.getElementById('btn-download-text').textContent = 'Release In Staging · Check Back Soon';
        document.getElementById('val-version').textContent = 'Staging Mode';
        document.getElementById('val-sha256').textContent = 'No active build published';
      }
    })
    .catch(function(err){
      console.error('Failed to load release info:', err);
    });
}

window.addEventListener('DOMContentLoaded', function(){
  updateUrls();
  loadLatestRelease();
});
