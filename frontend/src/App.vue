<script setup>
import { computed, onMounted, onUnmounted, ref } from 'vue'
import ParkingLot from './components/ParkingLot.vue'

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
let timer

const totals = computed(() => lots.value.reduce((sum, lot) => ({
  capacity: sum.capacity + lot.capacity,
  occupied: sum.occupied + lot.occupied,
  available: sum.available + lot.available
}), { capacity: 0, occupied: 0, available: 0 }))

const lastUpdated = ref('')

async function loadLots() {
  try {
    const response = await fetch('/api/parking-lots')
    if (!response.ok) throw new Error('주차 현황을 불러오지 못했습니다.')
    lots.value = await response.json()
    lots.value.forEach(lot => { if (edits.value[lot.id] === undefined) edits.value[lot.id] = lot.occupied })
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

function syncEdits() { lots.value.forEach(lot => { edits.value[lot.id] = lot.occupied }) }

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
  notice.value = ''
}

function change(id, amount, capacity) {
  edits.value[id] = Math.min(capacity, Math.max(0, Number(edits.value[id] || 0) + amount))
}

async function saveLot(lot) {
  const occupied = Math.min(lot.capacity, Math.max(0, Number(edits.value[lot.id])))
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
  edits.value[lot.id] = updated.occupied
  notice.value = `${updated.name} 현황을 저장했습니다.`
  saving.value = ''
}

function handleExpired() {
  authenticated.value = false
  showAdmin.value = false
  showLogin.value = true
  loginError.value = '로그인이 만료되었습니다. 다시 로그인해주세요.'
}

onMounted(() => { loadLots(); checkAuth(); timer = setInterval(loadLots, 10000) })
onUnmounted(() => clearInterval(timer))
</script>

<template>
  <main class="dashboard">
    <header>
      <div class="brand"><span class="brand-mark">P</span><div><b>은혜와 진리 교회</b><span>실시간 주차 안내</span></div></div>
      <div class="header-actions"><div class="live"><i></i> LIVE · {{ lastUpdated || '연결 중' }}</div><button v-if="authenticated" class="admin-button active" @click="showAdmin = !showAdmin">관리 중</button><button v-else class="admin-button" @click="showLogin = true">관리자</button></div>
    </header>

    <section class="intro">
      <div><p class="eyebrow">CHURCH PARKING GUIDE</p><h1>가장 여유로운 주차장을<br><em>한눈에 확인하세요.</em></h1></div>
      <div class="summary">
        <div><span>전체 주차면</span><strong>{{ totals.capacity }}</strong><small>대</small></div>
        <div><span>주차 가능</span><strong class="green">{{ totals.available }}</strong><small>대</small></div>
        <div><span>현재 이용</span><strong>{{ totals.occupied }}</strong><small>대</small></div>
      </div>
    </section>

    <section v-if="authenticated && showAdmin" class="admin-panel">
      <div class="admin-head"><div><span>ADMIN CONTROL</span><h2>주차 현황 관리</h2><p>{{ adminName }} 계정으로 로그인됨</p></div><button class="logout" @click="logout">로그아웃</button></div>
      <div class="admin-grid">
        <article v-for="lot in lots" :key="`admin-${lot.id}`" class="admin-lot">
          <div><span>P{{ lot.id }} · {{ lot.direction }}</span><b>{{ lot.name }}</b><small>총 {{ lot.capacity }}면</small></div>
          <div class="counter"><button @click="change(lot.id, -1, lot.capacity)" aria-label="한 대 감소">−</button><label><input v-model.number="edits[lot.id]" type="number" min="0" :max="lot.capacity"><span>이용 중</span></label><button @click="change(lot.id, 1, lot.capacity)" aria-label="한 대 증가">＋</button></div>
          <button class="save" :disabled="saving === lot.id" @click="saveLot(lot)">{{ saving === lot.id ? '저장 중…' : '현황 저장' }}</button>
        </article>
      </div>
      <div class="admin-bottom"><span>{{ notice || '변경할 이용 대수를 입력하고 저장하세요.' }}</span><button @click="simulate">데모 현황 생성</button></div>
    </section>

    <p v-if="error" class="error">{{ error }} 백엔드 서버가 실행 중인지 확인해주세요.</p>
    <section class="map" :class="{ loading }">
      <div class="road vertical"><span>교회로</span></div><div class="road horizontal"><span>은혜길</span></div>
      <div class="compass"><b>↑</b><span>N</span></div>
      <div class="church"><div class="cross">✝</div><div class="church-roof"></div><div class="church-body"><b>은혜와 진리 교회</b><span>GRACE CHURCH</span></div></div>
      <ParkingLot v-for="lot in lots" :key="lot.id" :lot="lot" :class="`lot-${lot.id}`" />
      <div class="trees trees-a">● ● ●</div><div class="trees trees-b">● ●</div>
      <div class="legend"><span><i class="dot free"></i>여유</span><span><i class="dot normal"></i>보통</span><span><i class="dot busy"></i>혼잡</span></div>
    </section>

    <footer><span>물결 높이는 현재 주차율을 나타냅니다.</span><button v-if="authenticated" @click="showAdmin = !showAdmin">{{ showAdmin ? '관리 화면 닫기' : '현황 관리' }}</button></footer>

    <div v-if="showLogin" class="modal-backdrop" @click.self="showLogin = false">
      <form class="login-modal" @submit.prevent="login">
        <button type="button" class="modal-close" aria-label="닫기" @click="showLogin = false">×</button>
        <span class="login-icon">P</span><p>ADMIN LOGIN</p><h2>관리자 로그인</h2><label>아이디<input v-model.trim="loginForm.username" autocomplete="username" required placeholder="관리자 아이디"></label><label>비밀번호<input v-model="loginForm.password" type="password" autocomplete="current-password" required placeholder="비밀번호"></label><p v-if="loginError" class="login-error">{{ loginError }}</p><button class="login-submit" type="submit">로그인</button>
      </form>
    </div>
  </main>
</template>
