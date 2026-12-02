window.WifiNative = window.Capacitor.Plugins.WifiNative;const $ = (id) => document.getElementById(id);
const permBox = $('permBox'), netList = $('netList'), detail = $('detail');

/* ---------- permissões ---------- */
async function askPerms(){
  const p = window.WifiNative;
  if(!p){ alert('Plugin nativo não encontrado. Rode npx cap sync.'); return; }
  await p.requestPermissions();
  permBox.classList.add('hidden');
}
$('btnPerm').onclick = askPerms;

/* ---------- scan real via nativo ---------- */
$('btnScan').onclick = async () => {
  if(!window.WifiNative){ alert('Plugin nativo ausente.'); return; }
  const ok = await window.WifiNative.hasPermissions();
  if(!ok){ permBox.classList.remove('hidden'); await askPerms(); }
  netList.innerHTML = '<p class="muted">Escaneando...</p>';
  try{
    const { networks } = await window.WifiNative.scan();
    if(!networks.length){ netList.innerHTML = '<p class="muted">Nenhuma rede. Ligue o WiFi e o GPS.</p>'; return; }
    netList.innerHTML = '';
    networks.sort((a,b)=>b.rssi-a.rssi).forEach(n=>{
      const d = document.createElement('div');
      d.className='net';
      d.innerHTML = `<div><b>${n.ssid||'<oculta>'}</b><small>${n.capabilities.includes('WPA')?'WPA':'Aberta'} · ${n.frequency}MHz</small></div><span class="rssi">${n.rssi}dBm</span>`;
      d.onclick = ()=> showDetail(n);
      netList.appendChild(d);
    });
  }catch(e){ netList.innerHTML = `<p class="muted">Erro: ${e.message||e}</p>`; }
};

function showDetail(n){
  detail.className='';
  detail.innerHTML = `<div class="mono">
SSID: ${n.ssid}<br>BSSID: ${n.bssid}<br>Segurança: ${n.capabilities}<br>Sinal: ${n.rssi} dBm<br>Freq: ${n.frequency} MHz</div>`;
  $('inpSSID').value = n.ssid;
}

/* ---------- teste de senhas comuns ---------- */
const COMUNS = ['12345678','123456789','1234567890','senha123','admin123','00000000','11111111','87654321','abc12345','wifi1234','internet','12341234','10203040','qwerty123','brasil123'];
$('btnBrute').onclick = async () => {
  const ssid = $('inpSSID').value.trim();
  if(!ssid) return alert('Informe o SSID.');
  if(!window.WifiNative) return alert('Plugin nativo ausente.');
  const out = $('bruteOut');
  out.textContent = '';
  for(const senha of COMUNS){
    out.textContent += `testando ${senha} ...\n`;
    try{
      const r = await window.WifiNative.testPassword(ssid, senha);
      if(r.connected){ out.textContent += `\n>>> CONECTOU com "${senha}"`; return; }
    }catch(e){ out.textContent += `falhou ${senha}\n`; }
  }
  out.textContent += '\nNenhuma senha da lista funcionou.';
};

/* ---------- senhas salvas ---------- */
const KEY='wifilab_saved';
const load = ()=> JSON.parse(localStorage.getItem(KEY)||'[]');
const save = (a)=> localStorage.setItem(KEY, JSON.stringify(a));
function renderSaved(){
  const a = load(), box = $('savedList');
  box.innerHTML = a.length? '' : '<p class="muted">Nenhuma.</p>';
  a.forEach((it,i)=>{
    const d = document.createElement('div');
    d.className='net';
    d.innerHTML = `<div><b>${it.ssid}</b><small>${it.pass}</small></div><button style="width:auto;padding:6px 10px;background:#26333d;color:#e6edf3">x</button>`;
    d.querySelector('button').onclick = ()=>{ const b=load(); b.splice(i,1); save(b); renderSaved(); };
    box.appendChild(d);
  });
}
$('btnSave').onclick = ()=>{
  const s=$('inpSaveSSID').value.trim(), p=$('inpSavePass').value.trim();
  if(!s||!p) return alert('Preencha SSID e senha.');
  const a=load(); a.push({ssid:s,pass:p}); save(a);
  $('inpSaveSSID').value=''; $('inpSavePass').value=''; renderSaved();
};
renderSaved();

/* ---------- ferramentas ---------- */
$('btnGen').onclick = ()=>{
  const c='ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789!@#$%&*';
  let s=''; for(let i=0;i<16;i++) s+=c[Math.floor(Math.random()*c.length)];
  $('genOut').textContent = s;
};
$('btnQR').onclick = async ()=>{
  if(!window.WifiNative) return alert('Plugin nativo ausente.');
 const { ssid } = await window.WifiNative.currentWifi();
  const reg = load().find(x => x.ssid === ssid);
  const pass = reg ? reg.pass : ''; 
  const payload = `WIFI:T:WPA;S:${ssid};P:${pass};;`;
  const qr = await import('https://cdn.jsdelivr.net/npm/qrcode@1.5.3/build/qrcode.min.js');
  $('qrOut').innerHTML='';
  const cv = document.createElement('canvas');
  await qr.toCanvas(cv, payload, { width: 240 });
  $('qrOut').appendChild(cv);
};
