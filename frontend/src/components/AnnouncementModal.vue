<script setup>
import { state, dismissAnnouncementPopup, fmtTime, userColor } from "../store.js";
</script>

<template>
  <div class="modal-mask">
    <div class="modal-card announcement-popup">
      <h2>
        <svg class="modal-title-ico" viewBox="0 0 24 24" aria-hidden="true"><path d="M4.5 10.5v3M4.5 12h6.5M11 12l8.5-5.5v11L11 12z"/><path d="M7 15.5h4l.8 4.5H7.8z"/></svg>
        公告
      </h2>
      <div class="announcement-popup-meta">
        <span class="announcement-author" :style="{ color: '#' + userColor(state.announcementPopup.author) }">{{ state.announcementPopup.author }}</span>
        <span class="announcement-time">{{ fmtTime(state.announcementPopup.created_at) }}</span>
      </div>
      <div class="announcement-popup-content">{{ state.announcementPopup.content }}</div>
      <button class="btn primary" type="button" @click="dismissAnnouncementPopup">我知道了</button>
    </div>
  </div>
</template>
