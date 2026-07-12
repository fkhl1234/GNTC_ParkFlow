<script setup>
import { computed } from 'vue'

const props = defineProps({ lot: { type: Object, required: true } })
const rate = computed(() => Math.round((props.lot.occupied / props.lot.capacity) * 100))
const hue = computed(() => Math.max(0, 132 - rate.value * 1.32))
const color = computed(() => `hsl(${hue.value} 72% 46%)`)
const state = computed(() => rate.value >= 85 ? '혼잡' : rate.value >= 55 ? '보통' : '여유')
const waterY = computed(() => 126 - (rate.value * 1.06))
const clipId = computed(() => `parking-shape-${props.lot.id}`)
const waveId = computed(() => `wave-gradient-${props.lot.id}`)

const spaces = [16, 38, 60, 82, 104, 126, 148]
const parkedCount = computed(() => Math.round(rate.value / 100 * spaces.length))
</script>

<template>
  <article class="parking-card" :style="{ '--water': color }">
    <div class="pin"><span>P{{ lot.id }}</span></div>

    <svg class="parking-svg" viewBox="0 0 180 142" role="img" :aria-label="`${lot.name}, ${lot.available}자리 남음`">
      <defs>
        <clipPath :id="clipId">
          <path d="M18 7 H151 Q169 7 169 25 V108 Q169 126 151 126 H29 Q11 126 11 108 V31 Q11 18 18 7Z" />
        </clipPath>
        <linearGradient :id="waveId" x1="0" y1="0" x2="0" y2="1">
          <stop offset="0" stop-color="white" stop-opacity=".18" />
          <stop offset="1" :stop-color="color" />
        </linearGradient>
        <filter :id="`shadow-${lot.id}`" x="-20%" y="-20%" width="140%" height="160%">
          <feDropShadow dx="0" dy="7" stdDeviation="6" flood-color="#173c32" flood-opacity=".18" />
        </filter>
      </defs>

      <path class="lot-ground" d="M18 7 H151 Q169 7 169 25 V108 Q169 126 151 126 H29 Q11 126 11 108 V31 Q11 18 18 7Z" :filter="`url(#shadow-${lot.id})`" />

      <g :clip-path="`url(#${clipId})`">
        <g class="liquid" :style="{ transform: `translateY(${waterY}px)` }">
          <rect x="-40" y="8" width="280" height="145" :fill="`url(#${waveId})`" />
          <path class="wave wave-back" d="M-180 10 C-150 -3 -120 -3 -90 10 S-30 23 0 10 S60 -3 90 10 S150 23 180 10 S240 -3 270 10 S330 23 360 10 V150 H-180Z" :fill="color" opacity=".5" />
          <path class="wave wave-front" d="M-180 12 C-145 27 -115 -3 -80 12 S-15 27 20 12 S85 -3 120 12 S185 27 220 12 S285 -3 320 12 S385 27 420 12 V150 H-180Z" :fill="color" opacity=".82" />
        </g>

        <g class="parking-lines">
          <path d="M13 35 H165 M13 98 H165 M90 35 V98" />
          <path v-for="x in spaces" :key="`top-${x}`" :d="`M${x} 12 V35`" />
          <path v-for="x in spaces" :key="`bottom-${x}`" :d="`M${x} 98 V123`" />
          <path class="drive-arrow" d="M77 67 H106 M100 60 L107 67 L100 74" />
        </g>

        <g class="cars">
          <g v-for="(x, index) in spaces.slice(0, parkedCount)" :key="x" :transform="`translate(${x - 7} 16)`">
            <rect width="14" height="17" rx="4" />
            <rect x="2.5" y="3" width="9" height="6" rx="2" class="car-window" />
          </g>
        </g>
      </g>

      <path class="lot-outline" d="M18 7 H151 Q169 7 169 25 V108 Q169 126 151 126 H29 Q11 126 11 108 V31 Q11 18 18 7Z" />
      <g class="parking-copy">
        <text x="23" y="54" class="direction">{{ lot.direction }} · {{ state }}</text>
        <text x="23" y="71" class="lot-name">{{ lot.name }}</text>
        <text x="23" y="91" class="available">{{ lot.available }}<tspan> 자리</tspan></text>
        <text x="153" y="91" text-anchor="end" class="percentage">{{ rate }}%</text>
      </g>
      <path class="entrance" d="M151 126 V133 H123 V126" />
      <text x="137" y="140" text-anchor="middle" class="entrance-label">IN / OUT</text>
    </svg>

    <div class="capacity"><span>{{ lot.occupied }}대 이용 중</span><b>총 {{ lot.capacity }}면</b></div>
  </article>
</template>
