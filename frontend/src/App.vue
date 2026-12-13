<script setup>
import { onMounted, onUnmounted, ref, computed } from "vue";
import { state, init, syncDetailFromHash, loadPendingPoints } from "./store.js";
import AppHeader from "./components/AppHeader.vue";
import LoginView from "./components/LoginView.vue";
import StatsPanel from "./components/StatsPanel.vue";
import MascotWidget from "./components/MascotWidget.vue";
import DailyReportPanel from "./components/DailyReportPanel.vue";
import StudyHeatmap from "./components/StudyHeatmap.vue";
import DailyReportListModal from "./components/DailyReportListModal.vue";
import DailyReportDetailModal from "./components/DailyReportDetailModal.vue";
import RecordEditor from "./components/RecordEditor.vue";
import FilterBar from "./components/FilterBar.vue";
import RecordList from "./components/RecordList.vue";
import DetailView from "./components/DetailView.vue";
import ProfileModal from "./components/ProfileModal.vue";
import PersonaPage from "./components/PersonaPage.vue";
import SettingsModal from "./components/SettingsModal.vue";
import SkinSettingsModal from "./components/SkinSettingsModal.vue";
import AiSettingsModal from "./components/AiSettingsModal.vue";
import ChangelogModal from "./components/ChangelogModal.vue";
import ImageLightbox from "./components/ImageLightbox.vue";
import NotifModal from "./components/NotifModal.vue";
import FavoriteModal from "./components/FavoriteModal.vue";
import MemoModal from "./components/MemoModal.vue";
import UpdateModal from "./components/UpdateModal.vue";
import AnnouncementModal from "./components/AnnouncementModal.vue";
import EmojiPanel from "./components/EmojiPanel.vue";
import AppDialog from "./components/AppDialog.vue";
import PersonaFx from "./components/PersonaFx.vue";
import SkinTransition from "./components/SkinTransition.vue";

// 移动端模块分页：feed=动态、daily=日报、stats=统计（桌面端由 CSS 忽略，三个模块同屏并列）
const tab = ref("feed");
// 统计面板首次渲染在隐藏容器里时画布宽度为 0，切到统计页时重挂载以按真实宽度重绘词云
const statsKey = ref(0);
// 移动端切页动画方向：next=向右翻页，prev=向左回翻
const TAB_ORDER = ["feed", "daily", "stats"];
const tabAnim = ref("");
let tabAnimTimer = null;
function switchTab(key) {
  if (tab.value === key) return;
  const dir = TAB_ORDER.indexOf(key) > TAB_ORDER.indexOf(tab.value) ? "next" : "prev";
  // 先挂方向类让当前 tab 滑出，下一帧再切 tab 让 CSS 属性选择器命中新 tab 开始滑入。
  // 如果先切 tab 再挂方向类，第一帧 DOM 已经是新页占位，方向类挂上去时旧 tab 已经被替换，
  // 用户会看到"先跳到新页，再翻页"的顿挫感。
  tabAnim.value = dir;
  requestAnimationFrame(() => {
    tab.value = key;
    if (key === "stats") statsKey.value++;
  });
  clearTimeout(tabAnimTimer);
  tabAnimTimer = setTimeout(() => { tabAnim.value = ""; }, 640);
  window.scrollTo({ top: 0, behavior: state.skin === "aero" ? "auto" : "smooth" });
}

// 其他组件请求切到某个模块（个人档案「查看所有记录」→ 动态页）
function onTabEvent(e) {
  if (TAB_ORDER.includes(e.detail)) switchTab(e.detail);
}

// hash ↔ 视图双向同步（#login 为登录视图，兼容旧 /login.html 跳转；#record/id 为详情页）
function onHash() {
  state.view = location.hash === "#login" ? "login" : "home";
  syncDetailFromHash();
}
window.addEventListener("hashchange", onHash);

// ---------- Hero 实时数据（不新增请求，全部来自已加载记录） ----------
const now = ref(new Date());
let clockTimer = null;

function shKey(d) {
  return new Intl.DateTimeFormat("en-CA", {
    timeZone: "Asia/Shanghai", year: "numeric", month: "2-digit", day: "2-digit",
  }).format(d);
}
const todayKey = computed(() => shKey(now.value));
const dateLabel = computed(() => {
  const d = now.value;
  const wd = ["SUNDAY", "MONDAY", "TUESDAY", "WEDNESDAY", "THURSDAY", "FRIDAY", "SATURDAY"][d.getDay()];
  const p = (n) => String(n).padStart(2, "0");
  return `${d.getFullYear()}.${p(d.getMonth() + 1)}.${p(d.getDate())} / ${wd}`;
});
const clock = computed(() => {
  const p = (n) => String(n).padStart(2, "0");
  return `${p(now.value.getHours())}:${p(now.value.getMinutes())}:${p(now.value.getSeconds())}`;
});
const dayMap = computed(() => {
  // 与右侧「学习打卡」保持一致：登录后只算自己的记录，未登录时仍为全站
  return state.user ? (state.dayStats.mine || {}) : (state.dayStats.all || {});
});
const todayCount = computed(() => dayMap.value[todayKey.value] || 0);
const participants = computed(() => state.dayStats.participants || 0);
const DAY_MS = 86400000;
const streak = computed(() => {
  const map = dayMap.value;
  const keyOf = (d) => d.toISOString().slice(0, 10);
  let d = new Date(todayKey.value + "T00:00:00Z");
  if (!(map[todayKey.value] > 0)) d = new Date(d.getTime() - DAY_MS);
  let n = 0;
  while (n < 400 && map[keyOf(d)] > 0) {
    n++;
    d = new Date(d.getTime() - DAY_MS);
  }
  return n;
});

// 切回标签页时再查一次未读加分（别人点赞/留言的累积会合并成一次动画）
function onVisibility() {
  if (document.visibilityState === "visible" && state.token) loadPendingPoints();
}

// 记录最近一次点击位置：弹窗从这里「翻出」，让入场画面从当前视线焦点长出来
// （样式在 style.css 的 .modal-card 入场动画里读取 --fx / --fy）
function trackFocus(e) {
  if (typeof e.clientX !== "number") return;
  // 键盘 Enter 触发的 click 坐标为 (0,0)，退回屏幕中心
  const x = e.clientX || window.innerWidth / 2;
  const y = e.clientY || window.innerHeight / 2;
  document.documentElement.style.setProperty("--fx", x + "px");
  document.documentElement.style.setProperty("--fy", y + "px");
}

onMounted(() => {
  init();
  clockTimer = setInterval(() => { now.value = new Date(); }, 1000);
  document.addEventListener("visibilitychange", onVisibility);
  document.addEventListener("click", trackFocus, true);
  window.addEventListener("studylog:tab", onTabEvent);
});
onUnmounted(() => {
  window.removeEventListener("hashchange", onHash);
  document.removeEventListener("visibilitychange", onVisibility);
  document.removeEventListener("click", trackFocus, true);
  window.removeEventListener("studylog:tab", onTabEvent);
  clearInterval(clockTimer);
  clearTimeout(tabAnimTimer);
});
</script>

<template>
  <LoginView v-if="state.view === 'login'" />
  <div v-else class="shell">
    <div class="p3-bg" aria-hidden="true">
      <div class="bg-grad"></div>
      <div class="bg-moon"></div>
      <div class="bg-rings"><i></i><i></i><i></i></div>
      <div class="bg-grid"></div>
      <div class="bg-scan"></div>
      <div class="bg-vignette"></div>
    </div>
    <AppHeader />
    <section v-if="!state.detailId && !state.persona.open" class="hero" :class="{ 'hero-tab-hide': tab !== 'feed' }">
      <div class="hero-lines" aria-hidden="true"></div>
      <div class="hero-main">
        <div class="hero-eyebrow"><i class="dot"></i>{{ dateLabel }}<span class="sl">/</span>AFTER SCHOOL</div>
        <h1 class="hero-title">
          <span class="line"><span>STUDY</span></span>
          <span class="line"><span class="outline">WITH YOUR</span></span>
          <span class="line"><span>FRIENDS</span><em class="cursor">_</em></span>
        </h1>
        <p class="hero-sub">把今天的努力，刻进明天的档案。</p>
        <div class="hero-stats">
          <div class="hs"><b>{{ todayCount }}</b><span>RECORDS<br>今日记录</span></div>
          <div class="hs"><b>{{ participants }}</b><span>MEMBERS<br>参与同学</span></div>
          <div class="hs"><b>{{ streak }}</b><span>DAY STREAK<br>连续打卡</span></div>
        </div>
      </div>
      <div class="hero-moon" aria-hidden="true">
        <div class="moon-halo"></div>
        <div class="moon-ring r1"></div>
        <div class="moon-ring r2"></div>
        <div class="moon-core"><span>{{ clock }}</span><small>LOCAL TIME</small></div>
        <div class="moon-tag">AFTER<br>SCHOOL</div>
        <i class="moon-spark s1"></i><i class="moon-spark s2"></i><i class="moon-spark s3"></i>
      </div>
      <div class="hero-code">ARCHIVE // 001</div>
    </section>
    <DetailView v-if="state.detailId" />
    <PersonaPage v-else-if="state.persona.open" />
    <div v-else class="workspace" :data-tab="tab" :data-anim="tabAnim || undefined">
      <main class="col-main">
        <RecordEditor v-if="state.token" />
        <FilterBar />
        <RecordList />
      </main>
      <aside class="col-side">
        <div class="module-block" data-module="daily">
          <DailyReportPanel :expanded="tab === 'daily'" />
        </div>
        <div class="module-block" data-module="heatmap">
          <StudyHeatmap />
        </div>
        <div class="module-block" data-module="stats">
          <StatsPanel :key="statsKey" />
        </div>
      </aside>
      <nav class="module-tabs" aria-label="模块切换">
        <button type="button" :class="{ on: tab === 'feed' }" @click="switchTab('feed')">
          <span class="mt-ico"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M5 3h9l5 5v13H5z"/><path d="M14 3v5h5"/><path d="M8 13h8M8 17h5"/></svg></span><span>动态</span>
        </button>
        <button type="button" :class="{ on: tab === 'daily' }" @click="switchTab('daily')">
          <span class="mt-ico"><svg viewBox="0 0 24 24" aria-hidden="true"><rect x="3.5" y="5" width="17" height="15"/><path d="M8 3v4M16 3v4M3.5 9.5h17"/><path d="M7.5 13h2M11 13h2M14.5 13h2M7.5 16.5h2M11 16.5h2"/></svg></span><span>日报</span>
        </button>
        <button type="button" :class="{ on: tab === 'stats' }" @click="switchTab('stats')">
          <span class="mt-ico"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M4 20V11M10 20V5M16 20v-6M22 20H2"/></svg></span><span>统计</span>
        </button>
      </nav>
    </div>
    <span v-if="state.version" class="ver-tag">v{{ state.version }}</span>
  </div>
  <EmojiPanel />
  <NotifModal v-if="state.notif.open" />
  <FavoriteModal v-if="state.favorites.open" />
  <MemoModal v-if="state.memo.open" />
  <ProfileModal v-if="state.profileOpen" />
  <SettingsModal v-if="state.settingsOpen" />
  <SkinSettingsModal v-if="state.skinSettingsOpen" />
  <AiSettingsModal v-if="state.aiSettingsOpen" />
  <ChangelogModal v-if="state.changelogOpen" />
  <ImageLightbox v-if="state.lightbox" />
  <UpdateModal v-if="state.update" />
  <AnnouncementModal v-if="state.announcementPopup" />
  <DailyReportListModal v-if="state.daily.listOpen" />
  <DailyReportDetailModal v-if="state.daily.detailOpen" />
  <AppDialog />
  <PersonaFx v-if="state.skin !== 'aero'" />
  <MascotWidget v-if="state.view !== 'login'" />
  <!-- P3 ⇄ P5 全屏转场（潮水 / 披风），常驻挂载、按需显示 -->
  <SkinTransition />
</template>
