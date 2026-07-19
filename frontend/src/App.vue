<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import ParkingLot from './components/ParkingLot.vue'
import blurredMap from './asset/지도_블러.png'
import suwonSanctuary from './asset/수원성전.png'
import educationCenter from './asset/교육관.png'

const lots = ref([])
const loading = ref(true)
const error = ref('')
const authenticated = ref(false)
const adminName = ref('')
const showLogin = ref(false)
const showAdmin = ref(false)
const loginForm = ref({ username: '', password: '' })
const loginError = ref('')
const edits = ref({})
const saving = ref('')
const notice = ref('')
const selectedLotId = ref(null)
const adminPanel = ref(null)
let timer
const saveTimers = new Map()

const totals = computed(() => lots.value.reduce((sum, lot) => ({
  capacity: sum.capacity + lot.capacity,
  occupied: sum.occupied + lot.occupied,
  available: sum.available + lot.available
}), { capacity: 0, occupied: 0, available: 0 }))

const lastUpdated = ref('')
const adminLots = computed(() => selectedLotId.value
  ? lots.value.filter(lot => lot.id === selectedLotId.value)
  : lots.value)

async function loadLots() {
  try {
    const response = await fetch('/api/parking-lots')
    if (!response.ok) throw new Error('주차 현황을 불러오지 못했습니다.')
    lots.value = await response.json()
    lots.value.forEach(lot => { if (edits.value[lot.id] === undefined) edits.value[lot.id] = lot.occupancyRate })
    lastUpdated.value = new Intl.DateTimeFormat('ko-KR', { hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date())
    error.value = ''
  } catch (e) { error.value = e.message } finally { loading.value = false }
}

async function simulate() {
  const response = await fetch('/api/parking-lots/simulate', { method: 'POST' })
  if (response.ok) { lots.value = await response.json(); syncEdits() }
  else if (response.status === 401) handleExpired()
  lastUpdated.value = new Intl.DateTimeFormat('ko-KR', { hour: '2-digit', minute: '2-digit', second: '2-digit' }).format(new Date())
}

function syncEdits() { lots.value.forEach(lot => { edits.value[lot.id] = lot.occupancyRate }) }

async function checkAuth() {
  const response = await fetch('/api/auth/status')
  if (response.ok) {
    const data = await response.json()
    authenticated.value = data.authenticated
    adminName.value = data.username
  }
}

async function login() {
  loginError.value = ''
  const response = await fetch('/api/auth/login', {
    method: 'POST', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(loginForm.value)
  })
  const data = await response.json()
  if (!response.ok) { loginError.value = data.message; return }
  authenticated.value = true
  adminName.value = data.username
  showLogin.value = false
  showAdmin.value = true
  loginForm.value.password = ''
  syncEdits()
}

async function logout() {
  await fetch('/api/auth/logout', { method: 'POST' })
  authenticated.value = false
  adminName.value = ''
  showAdmin.value = false
  selectedLotId.value = null
  notice.value = ''
}

async function saveLot(lot) {
  const rate = Math.min(100, Math.max(0, Number(edits.value[lot.id])))
  const occupied = Math.round(lot.capacity * rate / 100)
  saving.value = lot.id
  notice.value = ''
  const response = await fetch(`/api/parking-lots/${lot.id}`, {
    method: 'PATCH', headers: { 'Content-Type': 'application/json' }, body: JSON.stringify({ occupied })
  })
  if (response.status === 401) { handleExpired(); saving.value = ''; return }
  if (!response.ok) { notice.value = '저장하지 못했습니다.'; saving.value = ''; return }
  const updated = await response.json()
  const index = lots.value.findIndex(item => item.id === lot.id)
  lots.value[index] = updated
  edits.value[lot.id] = updated.occupancyRate
  notice.value = `${updated.name} 현황을 저장했습니다.`
  saving.value = ''
  if (selectedLotId.value === lot.id) closeLotAdmin()
}

function scheduleSave(lot) {
  clearTimeout(saveTimers.get(lot.id))
  saveTimers.set(lot.id, setTimeout(() => {
    saveTimers.delete(lot.id)
    saveLot(lot)
  }, 250))
}

function toggleAdmin() {
  selectedLotId.value = null
  showAdmin.value = !showAdmin.value
}

function openLotAdmin(lot) {
  if (!authenticated.value) return
  selectedLotId.value = lot.id
  showAdmin.value = true
}

function closeLotAdmin() {
  selectedLotId.value = null
  showAdmin.value = false
}

function handleExpired() {
  authenticated.value = false
  showAdmin.value = false
  showLogin.value = true
  loginError.value = '로그인이 만료되었습니다. 다시 로그인해주세요.'
}

onMounted(() => { loadLots(); checkAuth(); timer = setInterval(loadLots, 10000) })
onUnmounted(() => {
  clearInterval(timer)
  saveTimers.forEach(clearTimeout)
})
</script>

<template>
  <main class="dashboard">
    <header>
      <div class="brand"><span class="brand-mark">P</span><div><b>은혜와 진리 교회</b><span>실시간 주차 안내</span></div></div>
      <div class="header-actions"><div class="live"><i></i> LIVE · {{ lastUpdated || '연결 중' }}</div><button v-if="authenticated" class="admin-button active" @click="toggleAdmin">관리자</button><button v-else class="admin-button" @click="showLogin = true">성도</button></div>
    </header>

    <section class="intro">
      <div><p class="eyebrow">CHURCH PARKING GUIDE</p><h1>가장 여유로운 주차장을<br><em>한눈에 확인하세요.</em></h1></div>
      <div class="summary">
        <div><span>전체 주차면</span><strong>{{ totals.capacity }}</strong><small>대</small></div>
        <div><span>주차 가능</span><strong class="green">{{ totals.available }}</strong><small>대</small></div>
        <div><span>현재 이용</span><strong>{{ totals.occupied }}</strong><small>대</small></div>
      </div>
    </section>

    <div v-if="authenticated && showAdmin" class="admin-panel-shell" :class="{ modal: selectedLotId }" @click.self="closeLotAdmin">
    <section ref="adminPanel" class="admin-panel">
      <button v-if="selectedLotId" class="lot-modal-close" type="button" aria-label="팝업 닫기" @click="closeLotAdmin">×</button>
      <div class="admin-head"><div><span>ADMIN CONTROL</span><h2>{{ selectedLotId ? `${adminLots[0]?.name || ''} 관리` : '주차 현황 관리' }}</h2><p>{{ adminName }} 계정으로 로그인됨</p></div><button v-if="!selectedLotId" class="logout" @click="logout">로그아웃</button></div>
      <div class="admin-grid" :class="{ focused: selectedLotId }">
        <article v-for="lot in adminLots" :key="`admin-${lot.id}`" class="admin-lot">
          <div><span>P{{ lot.id }} · {{ lot.direction }}</span><b>{{ lot.name }}</b><small>총 {{ lot.capacity }}면</small></div>
          <div class="rate-control">
            <div><strong>{{ edits[lot.id] }}%</strong><span>약 {{ Math.round(lot.capacity * edits[lot.id] / 100) }}대 이용</span></div>
            <div class="vertical-slider">
              <input v-model.number="edits[lot.id]" type="range" min="0" max="100" step="1" orient="vertical" :style="{ '--rate': `${edits[lot.id]}%` }" :aria-label="`${lot.name} 주차율`" @input="scheduleSave(lot)">
            </div>
          </div>
        </article>
      </div>
      <div class="admin-bottom"><span>{{ notice || '슬라이더를 움직이면 주차율이 자동 저장됩니다.' }}</span><button @click="simulate">데모 현황 생성</button></div>
    </section>
    </div>

    <p v-if="error" class="error">{{ error }} 백엔드 서버가 실행 중인지 확인해주세요.</p>
    <section class="map" :class="{ loading }" :style="{ backgroundImage: `url(${blurredMap})` }">
      <div class="compass"><b>↑</b><span>N</span></div>
      <div class="building church-building">
        <img :src="suwonSanctuary" alt="수원성전">
        <b>수원성전</b>
      </div>
      <div class="building education-building">
        <img :src="educationCenter" alt="교육관">
        <b>교육관</b>
      </div>
      <ParkingLot v-for="lot in lots" :key="lot.id" :lot="lot" :class="[`lot-${lot.id}`, { manageable: authenticated }]" @click="openLotAdmin(lot)" />
      <div class="legend"><span><i class="dot free"></i>여유</span><span><i class="dot normal"></i>보통</span><span><i class="dot busy"></i>혼잡</span></div>
    </section>

    <footer><span>물결 높이는 현재 주차율을 나타냅니다.</span><button v-if="authenticated" @click="toggleAdmin">{{ showAdmin ? '관리 화면 닫기' : '현황 관리' }}</button></footer>

    <div v-if="showLogin" class="modal-backdrop" @click.self="showLogin = false">
      <form class="login-modal" @submit.prevent="login">
        <button type="button" class="modal-close" aria-label="닫기" @click="showLogin = false">×</button>
        <span class="login-icon">P</span><p>ADMIN LOGIN</p><h2>관리자 로그인</h2><label>아이디<input v-model.trim="loginForm.username" autocomplete="username" required placeholder="관리자 아이디"></label><label>비밀번호<input v-model="loginForm.password" type="password" autocomplete="current-password" required placeholder="비밀번호"></label><p v-if="loginError" class="login-error">{{ loginError }}</p><button class="login-submit" type="submit">로그인</button>
      </form>
    </div>
  </main>
</template>
