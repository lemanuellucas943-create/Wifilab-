const $ = (id) => document.getElementById(id);
const WifiNative = window.Capacitor.Plugins.WifiNative;
const Shizuku = window.Capacitor.Plugins.Shizuku;
const Wps = window.Capacitor.Plugins.Wps;

const permBox = $('permBox'), netList = $('netList'), detail = $('detail');
const shizOut = $('shizOut'), wpsLog = $('wpsLog');

/* ---------- permissões ---------- */
async function askPerms(){
  if(!WifiNative){ alert('Plugin nativo não encontrado. Rode npx cap sync.'); return; }
  await WifiNative.requestPermissions();
  permBox.classList.add('hidden');
}
$('btnPerm').onclick = askPerms;

/* ---------- scan ---------- */
$('btnScan').onclick = async () => {
  if(!WifiNative){ alert('Plugin nativo ausente.'); return; }
  const ok = await WifiNative.hasPermissions();
  if(!ok){ permBox.classList.remove('hidden'); await askPerms(); }
  netList.innerHTML = '<p class="muted">Escaneando...</p>';
  try{
    const { networks } = await WifiNative.scan();
    if(!networks.length){ netList.innerHTML = '<p class="muted">Nenhuma rede. Ligue o WiFi e o GPS.</p>'; return; }
    renderNets(networks);
  }catch(e){ netList.innerHTML = `<p class="muted">Erro: ${e.message||e}</p>`; }
};

function renderNets(networks){
  netList.innerHTML = '';
  networks.sort((a,b)=>b.rssi-a.rssi).forEach(n=>{
    const wps = (n.capabilities||'').toUpperCase().includes('[WPS]');
    const d = document.createElement('div');
    d.className = 'net';
    d.innerHTML = `<div><b>${n.ssid||'&lt;oculta
