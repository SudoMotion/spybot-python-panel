
var selectedApkFile = null;
var activePublishedRelease = null;
var adminToken = localStorage.getItem('mario_admin_token') || '';

function showToast(msg){
  var t = document.getElementById('toast');
  t.textContent = msg;
  t.classList.add('show');
  setTimeout(function(){ t.classList.remove('show'); }, 2200);
}

function getAuthHeaders(isJson){
  var headers = {};
  if (isJson) headers['Content-Type'] = 'application/json';
  if (adminToken) {
    headers['Authorization'] = 'Bearer ' + adminToken;
  }
  headers['X-Admin-Passcode'] = '1234';
  return headers;
}

function copyAutoDownloadUrl(){
  var url = window.location.origin + '/download/latest';
  navigator.clipboard.writeText(url).then(function(){
    showToast('Permanent Auto-Download URL copied!');
  });
}

function copyActiveSha(){
  if (activePublishedRelease && activePublishedRelease.sha256_hash){
    navigator.clipboard.writeText(activePublishedRelease.sha256_hash).then(function(){
      showToast('SHA-256 Checksum Copied!');
    });
  }
}

function copyTableSha(hash){
  navigator.clipboard.writeText(hash).then(function(){
    showToast('SHA-256 Hash Copied!');
  });
}

function openUploadModal(){
  document.getElementById('upload-modal').classList.add('show');
  resetUploadForm();
}

function closeUploadModal(){
  document.getElementById('upload-modal').classList.remove('show');
}

function resetUploadForm(){
  selectedApkFile = null;
  document.getElementById('apk-file-input').value = '';
  document.getElementById('dropzone-label').textContent = 'Click or drag & drop APK file here';
  document.getElementById('upload-progress-track').style.display = 'none';
  document.getElementById('upload-progress-stats').style.display = 'none';
  document.getElementById('upload-progress-fill').style.width = '0%';
  document.getElementById('btn-submit-upload').disabled = false;
  document.getElementById('btn-submit-upload').textContent = '⬆️ Upload to Cloud Storage';
}

// Drag & drop
var dropzone = document.getElementById('apk-dropzone');
if (dropzone){
  ['dragenter', 'dragover'].forEach(function(evt){
    dropzone.addEventListener(evt, function(e){
      e.preventDefault(); e.stopPropagation();
      dropzone.classList.add('dragover');
    });
  });
  ['dragleave', 'drop'].forEach(function(evt){
    dropzone.addEventListener(evt, function(e){
      e.preventDefault(); e.stopPropagation();
      dropzone.classList.remove('dragover');
    });
  });
  dropzone.addEventListener('drop', function(e){
    e.preventDefault(); e.stopPropagation();
    dropzone.classList.remove('dragover');
    var files = e.dataTransfer.files;
    if (files && files.length > 0){
      handleApkFile(files[0]);
    }
  });
}

function onApkFileSelected(input){
  if (input.files && input.files.length > 0){
    handleApkFile(input.files[0]);
  }
}

function handleApkFile(file){
  if (!file.name.toLowerCase().endsWith('.apk')){
    alert('Please select a valid Android APK file (.apk).');
    return;
  }
  selectedApkFile = file;
  var sizeFormatted = (file.size / (1024*1024)).toFixed(1) + ' MB';
  document.getElementById('dropzone-label').innerHTML = 'Selected: <strong style="color:var(--gold)">' + file.name + '</strong> (' + sizeFormatted + ')';

  var match = file.name.match(/v?(\d+\.\d+(\.\d+)?)/i);
  if (match && match[1]){
    document.getElementById('upload-version-name').value = match[1];
    var parts = match[1].split('.');
    var code = parseInt(parts[0] || '1') * 10 + parseInt(parts[1] || '0');
    if (parts[2]) code = code * 10 + parseInt(parts[2]);
    document.getElementById('upload-version-code').value = code || 26;
  }
}

function submitApkUpload(){
  if (!selectedApkFile){
    alert('Please select an APK file to upload.');
    return;
  }

  var verName = document.getElementById('upload-version-name').value.trim();
  var verCode = document.getElementById('upload-version-code').value.trim();
  var appName = document.getElementById('upload-app-name').value.trim() || 'M A R I O';
  var pkgName = document.getElementById('upload-pkg-name').value.trim() || 'com.mario.services';
  var changelog = document.getElementById('upload-changelog').value.trim();
  var publishNow = document.getElementById('chk-publish-now').checked;
  var replaceDup = document.getElementById('chk-replace-duplicate').checked;

  if (!verName){
    alert('Please enter a version name (e.g. 2.5.1)');
    return;
  }

  var formData = new FormData();
  formData.append('file', selectedApkFile);
  formData.append('version_name', verName);
  formData.append('version_code', verCode);
  formData.append('app_name', appName);
  formData.append('package_name', pkgName);
  formData.append('changelog', changelog);
  formData.append('publish_immediately', publishNow ? 'true' : 'false');
  formData.append('replace_existing', replaceDup ? 'true' : 'false');

  var btn = document.getElementById('btn-submit-upload');
  btn.disabled = true;
  btn.textContent = 'Uploading to Cloud...';

  var track = document.getElementById('upload-progress-track');
  var stats = document.getElementById('upload-progress-stats');
  var fill = document.getElementById('upload-progress-fill');
  var pctText = document.getElementById('upload-progress-pct');
  var speedText = document.getElementById('upload-progress-speed');

  track.style.display = 'block';
  stats.style.display = 'flex';

  var startTime = Date.now();
  var xhr = new XMLHttpRequest();
  xhr.open('POST', '/api/apk/upload', true);

  if (adminToken) {
    xhr.setRequestHeader('Authorization', 'Bearer ' + adminToken);
  }
  xhr.setRequestHeader('X-Admin-Passcode', '1234');

  xhr.upload.onprogress = function(e){
    if (e.lengthComputable){
      var pct = Math.round((e.loaded / e.total) * 100);
      fill.style.width = pct + '%';
      pctText.textContent = pct + '%';
      
      var elapsedSec = (Date.now() - startTime) / 1000;
      if (elapsedSec > 0.2){
        var speedMB = ((e.loaded / (1024*1024)) / elapsedSec).toFixed(1);
        speedText.textContent = (e.loaded / (1024*1024)).toFixed(1) + 'MB / ' + (e.total / (1024*1024)).toFixed(1) + 'MB (' + speedMB + ' MB/s)';
      }
    }
  };

  xhr.onload = function(){
    btn.disabled = false;
    btn.textContent = '⬆️ Upload to Cloud Storage';
    if (xhr.status === 200){
      var res = JSON.parse(xhr.responseText);
      showToast('✓ APK v' + verName + ' successfully uploaded and live!');
      closeUploadModal();
      loadStorageData();
    } else {
      var errRes = {};
      try { errRes = JSON.parse(xhr.responseText); } catch(e){}
      alert('Upload failed: ' + (errRes.details || errRes.message || errRes.error || 'Server error'));
    }
  };

  xhr.onerror = function(){
    btn.disabled = false;
    btn.textContent = '⬆️ Upload to Cloud Storage';
    alert('Network error while uploading APK.');
  };

  xhr.send(formData);
}

function loadStorageData(){
  fetch('/api/storage/metrics', { headers: getAuthHeaders(true) })
    .then(function(res){ return res.json(); })
    .then(function(data){
      if (data.success){
        document.getElementById('metric-total-uploads').textContent = data.total_uploads;
        document.getElementById('metric-storage-size').textContent = data.total_storage_formatted;
        document.getElementById('metric-active-ver').textContent = data.active_version ? ('v' + data.active_version) : 'None';
        document.getElementById('metric-total-downloads').textContent = (data.total_downloads || 0).toLocaleString();
        
        var badge = document.getElementById('spotlight-provider-badge');
        if (badge){
          badge.textContent = 'STORAGE: ' + data.provider.toUpperCase() + (data.bucket_name ? (' / ' + data.bucket_name) : '');
        }
        var topBadge = document.getElementById('top-storage-provider');
        if (topBadge){
          topBadge.textContent = 'STORAGE: ' + data.provider.toUpperCase();
        }
      }
    })
    .catch(function(e){ console.error(e); });

  fetch('/api/apk/releases', { headers: getAuthHeaders(true) })
    .then(function(res){ return res.json(); })
    .then(function(data){
      if (data.success){
        renderReleases(data.releases);
      }
    })
    .catch(function(e){ console.error(e); });
}

function renderReleases(releases){
  var tbody = document.getElementById('releases-table-body');
  document.getElementById('lbl-total-releases').textContent = releases.length + ' RELEASES';
  
  if (!releases || releases.length === 0){
    tbody.innerHTML = '<tr><td colspan="7" style="text-align:center;color:var(--dim);padding:24px">No APK releases found. Click "Upload New APK" to upload your first build.</td></tr>';
    document.getElementById('spotlight-ver-name').textContent = 'No published release';
    document.getElementById('spotlight-filename').textContent = '—';
    document.getElementById('spotlight-size').textContent = '—';
    document.getElementById('spotlight-sha256').textContent = '—';
    return;
  }

  var published = releases.find(function(r){ return r.is_published === 1; });
  if (published){
    activePublishedRelease = published;
    document.getElementById('spotlight-ver-name').textContent = (published.app_name || 'M A R I O') + ' v' + published.version_name + ' (Build ' + published.version_code + ')';
    document.getElementById('spotlight-filename').textContent = published.file_name;
    document.getElementById('spotlight-size').textContent = published.file_size_formatted;
    document.getElementById('spotlight-sha256').textContent = published.sha256_hash;
    document.getElementById('spotlight-downloads').textContent = (published.download_count || 0).toLocaleString() + ' Total Downloads';
    document.getElementById('spotlight-perm-url').textContent = window.location.origin + '/download/latest';
    document.getElementById('btn-spotlight-dl').href = '/download/latest';
  } else {
    activePublishedRelease = null;
    document.getElementById('spotlight-ver-name').textContent = 'No active published build (Staged)';
  }

  var html = '';
  releases.forEach(function(r){
    var statusBadge = '';
    var actionBtns = '';

    if (r.is_published === 1){
      statusBadge = '<span class="badge-status status-published">🟢 Published</span>';
      actionBtns += '<span style="font-size:11px;color:var(--success);font-weight:bold;margin-right:6px">Active</span>';
    } else {
      statusBadge = '<span class="badge-status status-archived">⚪ Staged</span>';
      actionBtns += '<button class="sm-btn sm-btn-publish" onclick="publishRelease(' + r.id + ')">🚀 Publish</button> ';
      actionBtns += '<button class="sm-btn sm-btn-rollback" onclick="rollbackRelease(' + r.id + ')">🔄 Rollback</button> ';
    }

    actionBtns += '<a href="/download/id/' + r.id + '" class="sm-btn sm-btn-dl" title="Download this version">⬇️</a> ';
    if (r.is_published !== 1){
      actionBtns += '<button class="sm-btn sm-btn-del" onclick="deleteRelease(' + r.id + ', \'' + r.version_name + '\')" title="Delete release">🗑️</button>';
    }

    var shortHash = r.sha256_hash.substring(0, 10) + '…';
    var dateStr = r.uploaded_at ? new Date(r.uploaded_at).toLocaleDateString() : '—';

    html += '<tr>' +
      '<td><strong style="color:#fff">v' + r.version_name + '</strong> <span style="font-size:10px;color:var(--dim)">(' + r.version_code + ')</span></td>' +
      '<td>' + r.file_name + '<br><span style="color:var(--dim);font-size:10px">' + r.file_size_formatted + '</span></td>' +
      '<td><code style="color:#38bdf8;font-size:10px" title="' + r.sha256_hash + '">' + shortHash + '</code> <button onclick="copyTableSha(\'' + r.sha256_hash + '\')" style="background:none;border:none;color:var(--gold);cursor:pointer;font-size:11px" title="Copy SHA-256">📋</button></td>' +
      '<td>' + dateStr + '</td>' +
      '<td><strong style="color:var(--success)">' + (r.download_count || 0) + '</strong></td>' +
      '<td>' + statusBadge + '</td>' +
      '<td><div class="action-btns">' + actionBtns + '</div></td>' +
      '</tr>';
  });
  tbody.innerHTML = html;
}

function publishRelease(id){
  fetch('/api/apk/' + id + '/publish', {
    method: 'POST',
    headers: getAuthHeaders(true)
  })
  .then(function(res){ return res.json(); })
  .then(function(data){
    if (data.success){
      showToast('✓ Release activated & published live!');
      loadStorageData();
    } else {
      alert(data.error || 'Failed to publish');
    }
  });
}

function rollbackRelease(id){
  if (confirm('Rollback to this earlier release? It will immediately become the active build behind /download/latest.')){
    publishRelease(id);
  }
}

function unpublishActiveRelease(){
  if (!activePublishedRelease) return;
  if (confirm('Unpublish this active release? The auto-download endpoint will display a staging notice until a new version is published.')){
    fetch('/api/apk/' + activePublishedRelease.id + '/unpublish', {
      method: 'POST',
      headers: getAuthHeaders(true)
    })
    .then(function(res){ return res.json(); })
    .then(function(data){
      if (data.success){
        showToast('Release unpublished');
        loadStorageData();
      }
    });
  }
}

function deleteRelease(id, verName){
  if (confirm('Permanently delete APK version v' + verName + ' from cloud storage and database? This action cannot be undone.')){
    fetch('/api/apk/' + id, {
      method: 'DELETE',
      headers: getAuthHeaders(true)
    })
    .then(function(res){ return res.json(); })
    .then(function(data){
      if (data.success){
        showToast('✓ Release deleted from storage');
        loadStorageData();
      } else {
        alert(data.error || 'Failed to delete');
      }
    });
  }
}

function openStorageSettings(){
  document.getElementById('storage-modal').classList.add('show');
  document.getElementById('storage-test-status').className = 'status-box';
  
  fetch('/api/storage/config', { headers: getAuthHeaders(true) })
    .then(function(res){ return res.json(); })
    .then(function(data){
      if (data.success && data.config){
        var c = data.config;
        document.getElementById('cfg-provider').value = c.provider || 'local';
        document.getElementById('cfg-endpoint').value = c.endpoint_url || '';
        document.getElementById('cfg-bucket').value = c.bucket_name || '';
        document.getElementById('cfg-keyid').value = c.access_key_id || '';
        document.getElementById('cfg-secret').value = '';
        document.getElementById('cfg-secret').placeholder = c.has_secret ? '•••••••••••••••• (Existing secret preserved)' : 'Enter secret access key';
        document.getElementById('cfg-region').value = c.region || 'auto';
        document.getElementById('cfg-pubdomain').value = c.public_domain || '';
        onProviderChanged(c.provider);
      }
    });
}

function closeStorageSettings(){
  document.getElementById('storage-modal').classList.remove('show');
}

function onProviderChanged(val){
  var fields = document.getElementById('cfg-cloud-fields');
  if (val === 'local'){
    fields.style.display = 'none';
  } else {
    fields.style.display = 'block';
    if (val === 'r2'){
      document.getElementById('cfg-endpoint').placeholder = 'https://<account_id>.r2.cloudflarestorage.com';
      document.getElementById('cfg-region').value = 'auto';
    } else if (val === 's3'){
      document.getElementById('cfg-endpoint').placeholder = 'https://s3.amazonaws.com';
      document.getElementById('cfg-region').value = 'us-east-1';
    } else if (val === 'minio'){
      document.getElementById('cfg-endpoint').placeholder = 'http://localhost:9000';
    }
  }
}

function testStorageConnection(){
  var box = document.getElementById('storage-test-status');
  box.className = 'status-box show warn';
  box.textContent = 'Probing cloud storage connectivity & credentials...';

  fetch('/api/storage/test', {
    method: 'POST',
    headers: getAuthHeaders(true)
  })
  .then(function(res){ return res.json(); })
  .then(function(data){
    if (data.success){
      box.className = 'status-box show ok';
      box.textContent = '✓ ' + data.message;
    } else {
      box.className = 'status-box show err';
      box.textContent = '✗ ' + (data.message || data.error);
    }
  })
  .catch(function(e){
    box.className = 'status-box show err';
    box.textContent = '✗ Network request failed: ' + e;
  });
}

function saveStorageSettings(){
  var configData = {
    provider: document.getElementById('cfg-provider').value,
    endpoint_url: document.getElementById('cfg-endpoint').value.trim(),
    bucket_name: document.getElementById('cfg-bucket').value.trim(),
    access_key_id: document.getElementById('cfg-keyid').value.trim(),
    secret_access_key: document.getElementById('cfg-secret').value.trim(),
    region: document.getElementById('cfg-region').value.trim() || 'auto',
    public_domain: document.getElementById('cfg-pubdomain').value.trim()
  };

  fetch('/api/storage/config', {
    method: 'POST',
    headers: getAuthHeaders(true),
    body: JSON.stringify(configData)
  })
  .then(function(res){ return res.json(); })
  .then(function(data){
    if (data.success){
      showToast('✓ Storage settings saved!');
      closeStorageSettings();
      loadStorageData();
    } else {
      alert(data.error || 'Failed to save');
    }
  });
}

window.addEventListener('DOMContentLoaded', function(){
  loadStorageData();
});
