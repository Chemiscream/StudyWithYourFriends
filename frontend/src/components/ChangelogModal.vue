<template>
  <div class="modal-mask" @click.self="close">
    <div class="modal-card changelog-card" role="dialog" aria-modal="true">
      <div class="modal-head">
        <h3><svg class="modal-title-ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M7 4.5h10a2 2 0 0 1 2 2v13a2 2 0 0 1-2 2H7a2 2 0 0 1-2-2v-13a2 2 0 0 1 2-2z"/><path d="M9 4.5V3h6v1.5"/><path d="M8.5 10h7M8.5 13.5h7M8.5 17h4.5"/></svg>日志</h3>
        <button class="modal-close" type="button" title="关闭" @click="close">✕</button>
      </div>
      <!-- 标签页：公告（管理员发布）/ 更新日志（历史版本） -->
      <div class="log-tabs">
        <button type="button" :class="{ on: tab === 'ann' }" @click="tab = 'ann'">公告</button>
        <button type="button" :class="{ on: tab === 'ver' }" @click="tab = 'ver'">更新日志</button>
      </div>

      <!-- 公告页：管理员发布 + 全部公告列表 -->
      <template v-if="tab === 'ann'">
        <div v-if="state.isAdmin" class="changelog-add">
          <textarea
            v-model="state.announcement.text"
            class="memo-input" rows="2" maxlength="1000"
            placeholder="发一条公告…（Enter 发布，Shift+Enter 换行）"
            @keydown.enter.exact.prevent="postAnnouncement"
          ></textarea>
          <button class="btn primary changelog-add-btn" type="button" :disabled="state.announcement.busy || !state.announcement.text.trim()" @click="postAnnouncement">发布</button>
        </div>
        <div class="changelog-list">
          <div v-if="state.announcement.loading" class="changelog-empty">加载中…</div>
          <div v-else-if="state.announcement.msg" class="changelog-empty">{{ state.announcement.msg }}</div>
          <div v-else-if="!state.announcement.items.length" class="changelog-empty">暂无公告</div>
          <div v-for="a in state.announcement.items" :key="a.id" class="changelog-item announcement-item">
            <div class="announcement-head">
              <span class="announcement-author" :style="{ color: '#' + userColor(a.author) }">{{ a.author }}</span>
              <span class="announcement-time">{{ fmtTime(a.created_at) }}</span>
              <button
                v-if="state.isAdmin"
                class="memo-del" type="button" title="删除这条公告"
                @click="deleteAnnouncement(a)"
              >
                <svg viewBox="0 0 24 24"><path d="M5 7h14M9.5 7V5h5v2M7.5 7l.8 12h7.4l.8-12"/></svg>
              </button>
            </div>
            <div class="announcement-content">{{ a.content }}</div>
          </div>
        </div>
      </template>

      <!-- 更新日志页：历史版本列表 / 单个版本详情 -->
      <template v-else>
        <div v-if="!detail" class="changelog-list">
          <button v-for="v in versions" :key="v.version" class="changelog-item" type="button" @click="detail = v">
            <span class="changelog-ver">v{{ v.version }}</span>
            <span class="changelog-summary">{{ v.notes[0] }}</span>
            <span class="settings-arrow"><svg viewBox="0 0 24 24" aria-hidden="true"><path d="M9 5l7 7-7 7"/></svg></span>
          </button>
          <div v-if="!versions.length && loaded" class="changelog-empty">暂无更新日志</div>
        </div>
        <div v-else class="changelog-list">
          <ul class="changelog-notes">
            <li v-for="(n, i) in detail.notes" :key="i">{{ n }}</li>
          </ul>
          <button class="btn ghost changelog-back" type="button" @click="detail = null"><svg class="inline-ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M14.5 5.5l-6.5 6.5 6.5 6.5"/></svg>返回版本列表</button>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup>
import { ref, onMounted } from "vue";
import { state, closeChangelog, postAnnouncement, deleteAnnouncement, fmtTime, userColor } from "../store.js";

const tab = ref("ann"); // ann=公告（默认）/ ver=更新日志
const versions = ref([]);
const loaded = ref(false);
const detail = ref(null);

function close() {
  closeChangelog();
}

onMounted(async () => {
  try {
    const res = await fetch("/api/versions").then((r) => r.json());
    if (res.ok) versions.value = res.versions || [];
  } catch (e) { /* 打开失败时显示空列表 */ }
  loaded.value = true;
});
</script>
