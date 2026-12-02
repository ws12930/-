<template>
  <div class="admin-page">
    <TopBar back="home" back-label="返回首页" />

    <div class="pg-shell mid">
      <header class="pg-head">
        <h1 class="pg-title grad-text">管 理 后 台</h1>
        <p class="pg-sub grad-text">文章 · 评论 · 私信 · 用户 · 签到 · 社区 · 举报 · 黑名单</p>
      </header>

      <div class="ad-tabs">
        <button
          v-for="item in tabs"
          :key="item.key"
          class="ad-tab"
          :class="{ on: tab === item.key }"
          type="button"
          @click="switchTab(item.key)"
        >
          {{ item.label }}
          <span v-if="item.key === 'reports' && pendingCount" class="ad-badge">{{ pendingCount }}</span>
        </button>
      </div>

      <!-- ================= 文章 ================= -->
      <section v-if="tab === 'posts'">
        <div class="ad-toolbar">
          <input
            v-model.trim="postQuery.keyword"
            class="ad-input"
            type="search"
            placeholder="按标题搜索"
            @keydown.enter="loadPosts(1)"
          />
          <select v-model="postQuery.status" class="ad-select" @change="loadPosts(1)">
            <option value="">全部状态</option>
            <option value="PUBLISHED">已发布</option>
            <option value="DRAFT">草稿</option>
          </select>
          <button class="g-btn g-btn-sm" :disabled="loading.posts" @click="loadPosts(1)">查询</button>
        </div>

        <p v-if="error.posts" class="ad-error">{{ error.posts }}</p>
        <div v-if="loading.posts && !posts.length" class="empty-state">
          <span class="es-ico">🌾</span><span>正在加载…</span>
        </div>
        <div v-else-if="!posts.length" class="empty-state">
          <span class="es-ico">🗂️</span><span>没有符合条件的文章</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="p in posts" :key="p.id" class="panel ad-row">
            <div class="ad-main">
              <div class="ad-line">
                <span v-if="p.pinned" class="ad-tag pin">顶</span>
                <span class="ad-tag" :class="isDraft(p) ? 'draft' : 'pub'">{{ isDraft(p) ? '草稿' : '已发布' }}</span>
                <a class="ad-title" :href="'#/posts/' + p.slug">{{ p.title || '（无标题）' }}</a>
              </div>
              <span class="ad-meta">
                #{{ p.id }} · 浏览 {{ p.viewCount ?? 0 }} · 赞 {{ p.likeCount ?? 0 }} · 评论 {{ p.commentCount ?? 0 }} ·
                {{ formatTime(p.createdAt) }}
              </span>
            </div>
            <div class="ad-actions">
              <button class="mini-btn" type="button" :disabled="busy" @click="togglePin(p)">
                {{ p.pinned ? '取消置顶' : '置顶' }}
              </button>
              <button class="mini-btn danger" type="button" :disabled="busy" @click="removePost(p)">删除</button>
            </div>
          </li>
        </ul>

        <Pager
          :current="postPage.current" :pages="postPage.pages" :total="postPage.total"
          :disabled="loading.posts" @go="loadPosts"
        />
      </section>

      <!-- ================= 评论审核 ================= -->
      <section v-else-if="tab === 'comments'">
        <div class="ad-toolbar">
          <input
            v-model.trim="commentQuery.keyword"
            class="ad-input"
            type="search"
            placeholder="按评论内容搜索"
            @keydown.enter="loadComments(1)"
          />
          <select v-model="commentQuery.status" class="ad-select" @change="loadComments(1)">
            <option value="ALL">全部评论</option>
            <option value="NORMAL">正常展示</option>
            <option value="HIDDEN">已隐藏</option>
          </select>
          <button class="g-btn g-btn-sm" :disabled="loading.comments" @click="loadComments(1)">查询</button>
        </div>

        <p v-if="error.comments" class="ad-error">{{ error.comments }}</p>
        <div v-if="loading.comments && !comments.length" class="empty-state">
          <span class="es-ico">💬</span><span>正在加载…</span>
        </div>
        <div v-else-if="!comments.length" class="empty-state">
          <span class="es-ico">💬</span><span>没有符合条件的评论</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="c in comments" :key="c.id" class="panel ad-row ad-row-top">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-tag" :class="c.hidden ? 'draft' : 'pub'">{{ c.hidden ? '已隐藏' : '正常' }}</span>
                <span class="ad-title plain">{{ c.authorName || '匿名用户' }}</span>
                <span class="ad-meta">
                  评论于
                  <a v-if="c.postSlug" class="ad-link" :href="'#/posts/' + c.postSlug">{{ c.postTitle || '（无标题）' }}</a>
                  <template v-else>{{ c.postTitle || '（文章已删除）' }}</template>
                </span>
              </div>
              <p class="ad-content">{{ c.content }}</p>
              <span class="ad-meta">#{{ c.id }} · 用户 {{ c.userId }} · {{ formatTime(c.createdAt) }}</span>
            </div>
            <div class="ad-actions">
              <button class="mini-btn" type="button" :disabled="busy" @click="toggleComment(c)">
                {{ c.hidden ? '恢复展示' : '隐藏下架' }}
              </button>
              <button class="mini-btn danger" type="button" :disabled="busy" @click="removeComment(c)">删除</button>
            </div>
          </li>
        </ul>

        <Pager
          :current="commentPage.current" :pages="commentPage.pages" :total="commentPage.total"
          :disabled="loading.comments" @go="loadComments"
        />
      </section>

      <!-- ================= 私信管理 ================= -->
      <section v-else-if="tab === 'messages'">
        <div class="ad-stats three">
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ messageSummary.total }}</span>
            <span class="ad-stat-label">私信总数</span>
          </div>
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ messageSummary.today }}</span>
            <span class="ad-stat-label">今日新增</span>
          </div>
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ messageSummary.unread }}</span>
            <span class="ad-stat-label">未读条数</span>
          </div>
        </div>

        <div class="ad-toolbar">
          <input
            v-model.trim="messageQuery.keyword"
            class="ad-input"
            type="search"
            placeholder="搜索私信内容 / 发送者 / 接收者"
            @keydown.enter="loadMessages(1)"
          />
          <button class="g-btn g-btn-sm" :disabled="loading.messages" @click="loadMessages(1)">查询</button>
        </div>

        <p v-if="error.messages" class="ad-error">{{ error.messages }}</p>
        <div v-if="loading.messages && !messages.length" class="empty-state">
          <span class="es-ico">✉️</span><span>正在加载…</span>
        </div>
        <div v-else-if="!messages.length" class="empty-state">
          <span class="es-ico">✉️</span><span>{{ messageQuery.keyword ? '没有匹配的私信' : '本站还没有私信往来' }}</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="m in messages" :key="m.id" class="panel ad-row ad-row-top">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-tag" :class="m.recalled ? 'draft' : (m.readFlag === 1 ? 'pub' : 'unread')">
                  {{ m.recalled ? '已撤回' : (m.readFlag === 1 ? '已读' : '未读') }}
                </span>
                <span class="ad-title plain">{{ m.senderName || '用户#' + m.senderId }}</span>
                <span class="ad-meta">→ {{ m.receiverName || '用户#' + m.receiverId }}</span>
              </div>
              <p class="ad-content">{{ m.recalled ? '发送者已撤回这条消息' : (m.content || '（空消息）') }}</p>
              <span class="ad-meta">#{{ m.id }} · {{ formatTime(m.createdAt) }}</span>
            </div>
            <div class="ad-actions">
              <button class="mini-btn danger" type="button" :disabled="busy" @click="removeMessage(m)">删除</button>
            </div>
          </li>
        </ul>

        <Pager
          :current="messagePage.current" :pages="messagePage.pages" :total="messagePage.total"
          :disabled="loading.messages" @go="loadMessages"
        />
      </section>

      <!-- ================= 用户 ================= -->
      <section v-else-if="tab === 'users'">
        <div class="ad-toolbar">
          <input
            v-model.trim="userQuery.keyword"
            class="ad-input"
            type="search"
            placeholder="按昵称 / 用户名搜索"
            @keydown.enter="loadUsers(1)"
          />
          <button class="g-btn g-btn-sm" :disabled="loading.users" @click="loadUsers(1)">查询</button>
        </div>

        <p v-if="error.users" class="ad-error">{{ error.users }}</p>
        <div v-if="!users.length" class="empty-state">
          <span class="es-ico">👥</span><span>{{ loading.users ? '正在加载…' : '没有匹配的用户' }}</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="u in users" :key="u.id" class="panel ad-row">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-tag" :class="u.role === 'ADMIN' ? 'admin' : 'pub'">{{ roleLabel(u.role) }}</span>
                <span class="ad-title plain">{{ u.nickname || u.username }}</span>
                <span class="ad-meta">@{{ u.username }}</span>
              </div>
              <span class="ad-meta">
                Lv{{ u.level }} · {{ u.title }} · {{ u.exp }} 经验 · {{ u.email || '未填邮箱' }} · {{ formatTime(u.createdAt) }}
              </span>
            </div>
            <div class="ad-actions">
              <span class="ad-tag" :class="u.status === 1 ? 'pub' : 'draft'">{{ u.status === 1 ? '正常' : '已禁用' }}</span>
              <!-- 升级 / 取消管理员权限：不能改自己，避免把自己锁在后台外面 -->
              <span v-if="isSelf(u)" class="ad-meta">当前账号</span>
              <button
                v-else
                class="mini-btn"
                :class="{ mutual: u.role !== 'ADMIN' }"
                type="button"
                :disabled="busy"
                @click="toggleRole(u)"
              >
                {{ u.role === 'ADMIN' ? '取消管理员' : '升级管理员' }}
              </button>
              <button class="mini-btn" type="button" :disabled="busy" @click="toggleUser(u)">
                {{ u.status === 1 ? '禁用' : '启用' }}
              </button>
            </div>
          </li>
        </ul>

        <Pager
          :current="userPage.current" :pages="userPage.pages" :total="userPage.total"
          :disabled="loading.users" @go="loadUsers"
        />
      </section>

      <!-- ================= 签到 ================= -->
      <section v-else-if="tab === 'checkins'">
        <div class="ad-stats">
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ summary.todayUsers }}</span>
            <span class="ad-stat-label">今日签到人数</span>
          </div>
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ summary.todayCount }}</span>
            <span class="ad-stat-label">今日签到次数</span>
          </div>
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ summary.totalCount }}</span>
            <span class="ad-stat-label">累计签到次数</span>
          </div>
          <div class="panel ad-stat">
            <span class="ad-stat-num">{{ summary.maxStreak }}</span>
            <span class="ad-stat-label">最长连续天数</span>
          </div>
        </div>

        <div class="ad-toolbar">
          <input
            v-model.trim="checkinQuery.keyword"
            class="ad-input"
            type="search"
            placeholder="按昵称 / 用户名搜索"
            @keydown.enter="loadCheckins(1)"
          />
          <button class="g-btn g-btn-sm" :disabled="loading.checkins" @click="loadCheckins(1)">查询</button>
        </div>

        <p v-if="error.checkins" class="ad-error">{{ error.checkins }}</p>
        <div v-if="loading.checkins && !checkins.length" class="empty-state">
          <span class="es-ico">📅</span><span>正在加载…</span>
        </div>
        <div v-else-if="!checkins.length" class="empty-state">
          <span class="es-ico">📅</span><span>还没有签到记录</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="k in checkins" :key="k.id" class="panel ad-row">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-title plain">{{ k.nickname || k.userName || '未知用户' }}</span>
                <span class="ad-meta">@{{ k.userName }}</span>
                <span class="ad-chip">+{{ k.expGained ?? 0 }} 经验</span>
              </div>
              <span class="ad-meta">
                {{ k.checkinDate }} 签到 · 连续 {{ k.streak ?? 1 }} 天 · {{ formatTime(k.createdAt) }}
              </span>
            </div>
          </li>
        </ul>

        <Pager
          :current="checkinPage.current" :pages="checkinPage.pages" :total="checkinPage.total"
          :disabled="loading.checkins" @go="loadCheckins"
        />
      </section>

      <!-- ================= 社区（吧）管理 ================= -->
      <section v-else-if="tab === 'community'">
        <div class="ad-toolbar">
          <input
            v-model.trim="categoryQuery.keyword"
            class="ad-input"
            type="search"
            placeholder="按吧名 / 简介搜索"
            @keydown.enter="loadCategories(1)"
          />
          <button class="g-btn g-btn-sm" :disabled="loading.community" @click="loadCategories(1)">查询</button>
        </div>

        <p v-if="error.community" class="ad-error">{{ error.community }}</p>
        <div v-if="loading.community && !categories.length" class="empty-state">
          <span class="es-ico">🏘️</span><span>正在加载…</span>
        </div>
        <div v-else-if="!categories.length" class="empty-state">
          <span class="es-ico">🏘️</span><span>没有匹配的吧</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="c in categories" :key="c.id" class="panel ad-row">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-tag" :class="c.status === 1 ? 'pub' : 'draft'">{{ c.status === 1 ? '启用中' : '已停用' }}</span>
                <span class="ad-title plain">{{ c.name }}</span>
                <span class="ad-chip">{{ c.postCount ?? 0 }} 篇帖子</span>
              </div>
              <span class="ad-meta">
                吧主：{{ c.ownerName || '官方 / 无吧主' }} · 标识 {{ c.slug }} · #{{ c.id }} · {{ formatTime(c.createdAt) }}
              </span>
              <span v-if="c.description" class="ad-meta">简介：{{ c.description }}</span>
            </div>
            <div class="ad-actions">
              <button class="mini-btn" type="button" :disabled="busy" @click="openCategoryDialog(c)">编辑</button>
              <button class="mini-btn" type="button" :disabled="busy" @click="toggleCategoryStatus(c)">
                {{ c.status === 1 ? '停用' : '启用' }}
              </button>
              <button class="mini-btn danger" type="button" :disabled="busy" @click="removeCategory(c)">删除</button>
            </div>
          </li>
        </ul>

        <Pager
          :current="categoryPage.current" :pages="categoryPage.pages" :total="categoryPage.total"
          :disabled="loading.community" @go="loadCategories"
        />
      </section>

      <!-- ================= 关键词黑名单 ================= -->
      <section v-else-if="tab === 'keywords'">
        <div class="ad-toolbar">
          <input
            v-model.trim="keywordInput"
            class="ad-input"
            type="text"
            maxlength="100"
            placeholder="输入要屏蔽的关键词，回车添加"
            @keydown.enter="addKeyword"
          />
          <button class="g-btn g-btn-sm" :disabled="loading.keywords || keywordSaving" @click="addKeyword">
            {{ keywordSaving ? '添加中…' : '＋ 添加关键词' }}
          </button>
        </div>
        <p class="ad-meta">命中启用中的关键词时，文章、评论、私信将无法发布。停用的词不参与拦截，可随时重新启用。</p>

        <p v-if="error.keywords" class="ad-error">{{ error.keywords }}</p>
        <div v-if="loading.keywords && !keywords.length" class="empty-state">
          <span class="es-ico">🚫</span><span>正在加载…</span>
        </div>
        <div v-else-if="!keywords.length" class="empty-state">
          <span class="es-ico">🚫</span><span>黑名单还是空的，添加一个关键词开始拦截</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="k in keywords" :key="k.id" class="panel ad-row">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-tag" :class="k.status === 1 ? 'pin' : 'draft'">
                  {{ k.status === 1 ? '启用中' : '已停用' }}
                </span>
                <span class="ad-title plain">{{ k.word }}</span>
              </div>
              <span class="ad-meta">#{{ k.id }} · {{ formatTime(k.createdAt) }}</span>
            </div>
            <div class="ad-actions">
              <button class="mini-btn" type="button" :disabled="busy" @click="toggleKeyword(k)">
                {{ k.status === 1 ? '停用' : '启用' }}
              </button>
              <button class="mini-btn danger" type="button" :disabled="busy" @click="removeKeyword(k)">删除</button>
            </div>
          </li>
        </ul>
      </section>

      <!-- ================= 举报 ================= -->
      <section v-else-if="tab === 'reports'">
        <div class="ad-toolbar">
          <select v-model="reportQuery.status" class="ad-select" @change="loadReports(1)">
            <option value="PENDING">待处理</option>
            <option value="HANDLED">已处理</option>
            <option value="IGNORED">已驳回</option>
            <option value="">全部</option>
          </select>
          <button class="g-btn g-btn-sm" :disabled="loading.reports" @click="loadReports(1)">刷新</button>
        </div>

        <p v-if="error.reports" class="ad-error">{{ error.reports }}</p>
        <div v-if="!reports.length" class="empty-state">
          <span class="es-ico">🫧</span><span>{{ loading.reports ? '正在加载…' : '暂无举报，风平浪静' }}</span>
        </div>

        <ul v-else class="ad-list">
          <li v-for="r in reports" :key="r.id" class="panel ad-row">
            <div class="ad-main">
              <div class="ad-line">
                <span class="ad-tag" :class="r.status === 0 ? 'draft' : 'pub'">{{ r.statusText }}</span>
                <span class="ad-title plain">{{ typeLabel(r.targetType) }} #{{ r.targetId }}</span>
                <span class="ad-chip">{{ r.reason }}</span>
              </div>
              <span v-if="r.targetSnapshot" class="ad-meta">内容：{{ r.targetSnapshot }}</span>
              <span v-if="r.detail" class="ad-meta">说明：{{ r.detail }}</span>
              <span class="ad-meta">举报人：{{ r.reporterName || '匿名' }} · {{ formatTime(r.createdAt) }}</span>
            </div>
            <div v-if="r.status === 0" class="ad-actions">
              <button class="mini-btn" type="button" :disabled="busy" @click="resolveReport(r, 'HANDLED')">已处理</button>
              <button class="mini-btn danger" type="button" :disabled="busy" @click="resolveReport(r, 'IGNORED')">驳回</button>
            </div>
          </li>
        </ul>

        <Pager
          :current="reportPage.current" :pages="reportPage.pages" :total="reportPage.total"
          :disabled="loading.reports" @go="loadReports"
        />
      </section>
    </div>

    <div v-if="toast" class="ad-toast">{{ toast }}</div>

    <!-- 编辑吧信息：管理员可以改名 -->
    <div v-if="categoryDialog" class="ad-mask" @click.self="closeCategoryDialog">
      <div class="panel ad-dialog">
        <h3 class="ad-dialog-title grad-text">编 辑 吧 信 息</h3>
        <input
          v-model.trim="categoryForm.name"
          class="ad-input full"
          type="text"
          maxlength="20"
          placeholder="吧名，2-20 个字"
        />
        <textarea
          v-model.trim="categoryForm.description"
          class="ad-input full"
          rows="3"
          maxlength="200"
          placeholder="一句话介绍这个吧（选填）"
        ></textarea>
        <p class="ad-meta">管理员改名后，吧的 URL 标识（{{ categoryForm.slug }}）保持不变，旧链接照常可访问。</p>
        <p v-if="categoryDialogError" class="ad-error">{{ categoryDialogError }}</p>
        <div class="ad-dialog-actions">
          <button class="g-btn g-btn-sm" type="button" :disabled="categorySaving" @click="submitCategoryDialog">
            {{ categorySaving ? '保存中…' : '保 存' }}
          </button>
          <button class="g-btn g-btn-sm ad-cancel" type="button" @click="closeCategoryDialog">取 消</button>
        </div>
      </div>
    </div>

    <ConfirmDialog :state="confirmState" @confirm="confirm" @close="close" />
  </div>
</template>

<script setup>
import { SESSION_ME_KEY } from '../utils/constants'
import { onMounted, reactive, ref } from 'vue'
import TopBar from '../components/TopBar.vue'
import Pager from '../components/Pager.vue'
import ConfirmDialog from '../components/ConfirmDialog.vue'
import { useConfirm } from '../composables/useConfirm'
import { deletePost, setPinned } from '../api/blog'
import { listKeywords, addKeyword as apiAddKeyword, setKeywordStatus, deleteKeyword } from '../api/blacklist'
import {
  adminPosts,
  adminUsers,
  adminReports,
  adminComments,
  adminCheckins,
  adminCheckinSummary,
  adminMessages,
  adminMessageSummary,
  adminCategories,
  setUserStatus,
  setUserRole,
  setCommentStatus,
  deleteComment,
  deleteAdminMessage,
  deleteAdminCategory,
  setCategoryStatus,
  updateAdminCategory,
  handleReport
} from '../api/admin'

const tabs = [
  { key: 'posts', label: '文章' },
  { key: 'comments', label: '评论' },
  { key: 'messages', label: '私信' },
  { key: 'users', label: '用户' },
  { key: 'checkins', label: '签到' },
  { key: 'community', label: '社区' },
  { key: 'keywords', label: '黑名单' },
  { key: 'reports', label: '举报' }
]
const tab = ref('posts')

const posts = ref([])
const comments = ref([])
const messages = ref([])
const users = ref([])
const checkins = ref([])
const categories = ref([])
const keywords = ref([])
const reports = ref([])

const postPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const commentPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const messagePage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const userPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const checkinPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const categoryPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const keywordPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })
const reportPage = reactive({ current: 1, size: 10, total: 0, pages: 1 })

const postQuery = reactive({ keyword: '', status: '' })
const commentQuery = reactive({ keyword: '', status: 'ALL' })
const messageQuery = reactive({ keyword: '' })
const userQuery = reactive({ keyword: '' })
const checkinQuery = reactive({ keyword: '' })
const categoryQuery = reactive({ keyword: '' })
const reportQuery = reactive({ status: 'PENDING' })

const loading = reactive({
  posts: false,
  comments: false,
  messages: false,
  users: false,
  checkins: false,
  community: false,
  keywords: false,
  reports: false
})
const error = reactive({
  posts: '',
  comments: '',
  messages: '',
  users: '',
  checkins: '',
  community: '',
  keywords: '',
  reports: ''
})
const summary = reactive({ todayUsers: 0, todayCount: 0, totalCount: 0, maxStreak: 0 })
const messageSummary = reactive({ total: 0, today: 0, unread: 0 })
const pendingCount = ref(0)
const busy = ref(false)
const toast = ref('')
let toastTimer = null

/** 当前登录的管理员 id：判断「不能改自己的角色」 */
const myId = (() => {
  try {
    return JSON.parse(localStorage.getItem(SESSION_ME_KEY) || 'null')?.id || null
  } catch {
    return null
  }
})()

const { state: confirmState, ask: askConfirm, confirm, close } = useConfirm()

const TYPE_LABEL = { POST: '文章', COMMENT: '评论', USER: '用户' }
const typeLabel = (t) => TYPE_LABEL[t] || t || '内容'

function showToast(message) {
  toast.value = message
  clearTimeout(toastTimer)
  toastTimer = setTimeout(() => (toast.value = ''), 2400)
}

function formatTime(v) {
  if (!v) return ''
  return String(v).replace('T', ' ').slice(0, 16)
}

function isDraft(p) {
  return String(p.status || '').toUpperCase() === 'DRAFT'
}

const ROLE_LABEL = { ADMIN: '管理员', USER: '普通用户' }
const roleLabel = (role) => ROLE_LABEL[String(role || '').toUpperCase()] || role || '普通用户'
const isSelf = (user) => !!myId && user.id === myId

function pickPage(target, data) {
  target.current = data?.current || 1
  target.total = data?.total || 0
  target.pages = data?.pages || 1
}

async function loadPosts(next = 1) {
  loading.posts = true
  error.posts = ''
  try {
    const res = await adminPosts({
      current: next,
      size: postPage.size,
      keyword: postQuery.keyword,
      status: postQuery.status
    })
    posts.value = res.data?.records || []
    pickPage(postPage, res.data)
  } catch (e) {
    error.posts = e.message || '加载失败'
    posts.value = []
  } finally {
    loading.posts = false
  }
}

async function loadComments(next = 1) {
  loading.comments = true
  error.comments = ''
  try {
    const res = await adminComments({
      current: next,
      size: commentPage.size,
      keyword: commentQuery.keyword,
      status: commentQuery.status
    })
    comments.value = res.data?.records || []
    pickPage(commentPage, res.data)
  } catch (e) {
    error.comments = e.message || '加载失败'
    comments.value = []
  } finally {
    loading.comments = false
  }
}

/* ================= 私信 ================= */

async function loadMessages(next = 1) {
  loading.messages = true
  error.messages = ''
  try {
    const res = await adminMessages({
      current: next,
      size: messagePage.size,
      keyword: messageQuery.keyword
    })
    messages.value = res.data?.records || []
    pickPage(messagePage, res.data)
  } catch (e) {
    error.messages = e.message || '加载失败'
    messages.value = []
  } finally {
    loading.messages = false
  }
  loadMessageSummary()
}

async function loadMessageSummary() {
  try {
    const res = await adminMessageSummary()
    Object.assign(messageSummary, res.data || {})
  } catch (e) {
    /* 概览失败不影响列表 */
  }
}

function removeMessage(message) {
  askConfirm({
    title: '删 除 私 信',
    message: '确定删除这条私信吗？',
    detail: `${message.senderName || '用户#' + message.senderId} → ${message.receiverName || '用户#' + message.receiverId}：`
      + `${(message.content || '（空消息）').slice(0, 40)}`,
    confirmText: '删 除',
    danger: true,
    onConfirm: async () => {
      busy.value = true
      try {
        await deleteAdminMessage(message.id)
        showToast('私信已删除')
        loadMessages(messagePage.current)
      } catch (e) {
        showToast(e.message || '删除失败')
      } finally {
        busy.value = false
      }
    }
  })
}

async function loadUsers(next = 1) {
  loading.users = true
  error.users = ''
  try {
    const res = await adminUsers({ current: next, size: userPage.size, keyword: userQuery.keyword })
    users.value = res.data?.records || []
    pickPage(userPage, res.data)
  } catch (e) {
    error.users = e.message || '加载失败'
    users.value = []
  } finally {
    loading.users = false
  }
}

async function loadCheckins(next = 1) {
  loading.checkins = true
  error.checkins = ''
  try {
    const res = await adminCheckins({
      current: next,
      size: checkinPage.size,
      keyword: checkinQuery.keyword
    })
    checkins.value = res.data?.records || []
    pickPage(checkinPage, res.data)
  } catch (e) {
    error.checkins = e.message || '加载失败'
    checkins.value = []
  } finally {
    loading.checkins = false
  }
  loadSummary()
}

async function loadSummary() {
  try {
    const res = await adminCheckinSummary()
    Object.assign(summary, res.data || {})
  } catch (e) {
    /* 概览失败不影响列表 */
  }
}

/* ================= 社区（吧） ================= */

async function loadCategories(next = 1) {
  loading.community = true
  error.community = ''
  try {
    const res = await adminCategories({
      current: next,
      size: categoryPage.size,
      keyword: categoryQuery.keyword
    })
    categories.value = res.data?.records || []
    pickPage(categoryPage, res.data)
  } catch (e) {
    error.community = e.message || '加载失败'
    categories.value = []
  } finally {
    loading.community = false
  }
}

async function toggleCategoryStatus(category) {
  const next = category.status === 1 ? 0 : 1
  const apply = async () => {
    busy.value = true
    try {
      await setCategoryStatus(category.id, next)
      category.status = next
      showToast(next === 1 ? '吧已启用' : '吧已停用，前台不再展示')
    } catch (e) {
      showToast(e.message || '操作失败')
    } finally {
      busy.value = false
    }
  }
  if (next === 0) {
    askConfirm({
      title: '停 用 吧',
      message: `确定停用『${category.name}』吗？`,
      detail: '停用后社区广场不再展示这个吧，帖子与数据都会保留，可随时重新启用。',
      confirmText: '停 用',
      onConfirm: apply
    })
    return
  }
  apply()
}

const categoryDialog = ref(false)
const categoryForm = reactive({ id: null, name: '', description: '', slug: '' })
const categoryDialogError = ref('')
const categorySaving = ref(false)

function openCategoryDialog(category) {
  categoryDialogError.value = ''
  categoryForm.id = category.id
  categoryForm.name = category.name || ''
  categoryForm.description = category.description || ''
  categoryForm.slug = category.slug || ''
  categoryDialog.value = true
}

function closeCategoryDialog() {
  if (categorySaving.value) return
  categoryDialog.value = false
  categoryDialogError.value = ''
}

async function submitCategoryDialog() {
  if (categorySaving.value) return
  const name = categoryForm.name.trim()
  if (name.length < 2 || name.length > 20) {
    categoryDialogError.value = '吧名需要 2-20 个字'
    return
  }
  categorySaving.value = true
  categoryDialogError.value = ''
  try {
    const res = await updateAdminCategory(categoryForm.id, name, categoryForm.description)
    categoryDialog.value = false
    showToast(res.message || '吧信息已更新')
    loadCategories(categoryPage.current)
  } catch (e) {
    categoryDialogError.value = e.message || '保存失败'
  } finally {
    categorySaving.value = false
  }
}

function removeCategory(category) {
  askConfirm({
    title: '删 除 吧',
    message: `确定删除『${category.name}』吗？`,
    detail: '只有没有帖子的吧才能删除，删除后无法恢复。',
    confirmText: '删 除',
    danger: true,
    onConfirm: async () => {
      busy.value = true
      try {
        await deleteAdminCategory(category.id)
        showToast('吧已删除')
        loadCategories(categoryPage.current)
      } catch (e) {
        showToast(e.message || '删除失败')
      } finally {
        busy.value = false
      }
    }
  })
}

/* ================= 关键词黑名单 ================= */
const keywordInput = ref('')
const keywordSaving = ref(false)

async function loadKeywords() {
  loading.keywords = true
  error.keywords = ''
  try {
    const res = await listKeywords()
    keywords.value = res.data || []
  } catch (e) {
    error.keywords = e.message || '加载失败'
    keywords.value = []
  } finally {
    loading.keywords = false
  }
}

async function addKeyword() {
  const word = keywordInput.value.trim()
  if (!word) return
  keywordSaving.value = true
  try {
    await apiAddKeyword(word)
    keywordInput.value = ''
    loadKeywords()
  } catch (e) {
    error.keywords = e.message || '添加失败'
  } finally {
    keywordSaving.value = false
  }
}

async function toggleKeyword(k) {
  const next = k.status === 1 ? 0 : 1
  busy.value = true
  try {
    await setKeywordStatus(k.id, next)
    k.status = next
    showToast(next === 1 ? '关键词已启用' : '关键词已停用')
  } catch (e) {
    showToast(e.message || '操作失败')
  } finally {
    busy.value = false
  }
}

function removeKeyword(k) {
  askConfirm({
    title: '删 除 关 键 词',
    message: `确定从黑名单删除「${k.word}」吗？`,
    detail: '删除后该词将不再拦截发布内容。',
    confirmText: '删 除',
    danger: true,
    onConfirm: async () => {
      busy.value = true
      try {
        await deleteKeyword(k.id)
        showToast('关键词已删除')
        loadKeywords()
      } catch (e) {
        showToast(e.message || '删除失败')
      } finally {
        busy.value = false
      }
    }
  })
}

async function loadReports(next = 1) {
  loading.reports = true
  error.reports = ''
  try {
    const res = await adminReports({ current: next, size: reportPage.size, status: reportQuery.status })
    reports.value = res.data?.records || []
    pickPage(reportPage, res.data)
  } catch (e) {
    error.reports = e.message || '加载失败'
    reports.value = []
  } finally {
    loading.reports = false
  }
}

async function refreshPending() {
  try {
    const res = await adminReports({ current: 1, size: 1, status: 'PENDING' })
    pendingCount.value = res.data?.total || 0
  } catch {
    pendingCount.value = 0
  }
}

function switchTab(key) {
  if (tab.value === key) return
  tab.value = key
  if (key === 'posts' && !posts.value.length) loadPosts(1)
  else if (key === 'comments') loadComments(commentPage.current)
  else if (key === 'messages') loadMessages(messagePage.current)
  else if (key === 'users' && !users.value.length) loadUsers(1)
  else if (key === 'checkins') loadCheckins(checkinPage.current)
  else if (key === 'community') loadCategories(categoryPage.current)
  else if (key === 'keywords') loadKeywords()
  else if (key === 'reports' && !reports.value.length) loadReports(1)
}

async function togglePin(post) {
  busy.value = true
  try {
    const res = await setPinned(post.id, !post.pinned)
    post.pinned = res.data?.pinned ?? !post.pinned
    showToast(post.pinned ? '已置顶' : '已取消置顶')
  } catch (e) {
    showToast(e.message || '操作失败')
  } finally {
    busy.value = false
  }
}

function removePost(post) {
  askConfirm({
    title: '删 除 文 章',
    message: `确定删除《${post.title || '无标题'}》吗？`,
    detail: '删除后无法恢复，文章下的评论也会一并消失。',
    confirmText: '删 除',
    danger: true,
    onConfirm: async () => {
      busy.value = true
      try {
        await deletePost(post.id)
        showToast('文章已删除')
        loadPosts(postPage.current)
      } catch (e) {
        showToast(e.message || '删除失败')
      } finally {
        busy.value = false
      }
    }
  })
}

async function toggleComment(comment) {
  const next = comment.hidden ? 'NORMAL' : 'HIDDEN'
  busy.value = true
  try {
    await setCommentStatus(comment.id, next)
    comment.hidden = next === 'HIDDEN'
    comment.status = next
    showToast(comment.hidden ? '评论已隐藏，前台不再展示' : '评论已恢复展示')
    if (commentQuery.status !== 'ALL') loadComments(commentPage.current)
  } catch (e) {
    showToast(e.message || '操作失败')
  } finally {
    busy.value = false
  }
}

function removeComment(comment) {
  askConfirm({
    title: '删 除 评 论',
    message: '确定删除这条评论吗？',
    detail: `作者：${comment.authorName || '匿名'} · 内容：${(comment.content || '').slice(0, 40)}`,
    confirmText: '删 除',
    danger: true,
    onConfirm: async () => {
      busy.value = true
      try {
        await deleteComment(comment.id)
        showToast('评论已删除')
        loadComments(commentPage.current)
      } catch (e) {
        showToast(e.message || '删除失败')
      } finally {
        busy.value = false
      }
    }
  })
}

async function toggleUser(user) {
  const next = user.status === 1 ? 0 : 1
  if (next === 0) {
    askConfirm({
      title: '禁 用 账 号',
      message: `确定禁用 ${user.nickname || user.username} 吗？`,
      detail: '禁用后该账号无法登录、不能发帖评论，可随时重新启用。',
      confirmText: '禁 用',
      danger: true,
      onConfirm: () => applyUserStatus(user, next)
    })
    return
  }
  applyUserStatus(user, next)
}

async function applyUserStatus(user, next) {
  busy.value = true
  try {
    await setUserStatus(user.id, next)
    user.status = next
    showToast(next === 1 ? '账号已启用' : '账号已禁用')
  } catch (e) {
    showToast(e.message || '操作失败')
  } finally {
    busy.value = false
  }
}

/** 升级 / 取消管理员权限（后端同样禁止修改自己的角色） */
function toggleRole(user) {
  const promote = String(user.role || '').toUpperCase() !== 'ADMIN'
  const name = user.nickname || user.username
  askConfirm({
    title: promote ? '升 级 管 理 员' : '取 消 管 理 员',
    message: promote ? `确定把 ${name} 升级为管理员吗？` : `确定取消 ${name} 的管理员权限吗？`,
    detail: promote
      ? '升级后该用户可以进入后台，管理文章、评论、私信与社区内容。'
      : '取消后该用户将立即失去后台入口与所有管理权限。',
    confirmText: promote ? '升 级' : '取 消 权 限',
    danger: !promote,
    onConfirm: async () => {
      busy.value = true
      try {
        const res = await setUserRole(user.id, promote ? 'ADMIN' : 'USER')
        user.role = promote ? 'ADMIN' : 'USER'
        showToast(res.message || (promote ? '已升级为管理员' : '已取消管理员权限'))
      } catch (e) {
        showToast(e.message || '操作失败')
      } finally {
        busy.value = false
      }
    }
  })
}

async function resolveReport(report, status) {
  busy.value = true
  try {
    await handleReport(report.id, status)
    showToast(status === 'HANDLED' ? '举报已处理' : '举报已驳回')
    loadReports(reportPage.current)
    refreshPending()
  } catch (e) {
    showToast(e.message || '操作失败')
  } finally {
    busy.value = false
  }
}

onMounted(() => {
  loadPosts(1)
  refreshPending()
  loadSummary()
})
</script>

<style scoped>
/* height:100% + overflow-y:auto：全站 html/body/#app 都是 overflow:hidden，
   页面必须自己成为滚动容器，否则内容一长就被裁掉（以前这里写 min-height:100vh 就没有滚动条）。
   底部留白交给 .pg-shell 统一处理，避免两处叠加算出双倍空白。 */
.admin-page {
  height: 100%;
  overflow-y: auto;
  padding-bottom: 0;
  scroll-behavior: smooth;
}

/* 细滚动条，和暗色主题贴合 */
.admin-page::-webkit-scrollbar {
  width: 8px;
}

.admin-page::-webkit-scrollbar-thumb {
  background: rgba(143, 208, 174, 0.22);
  border-radius: 999px;
}

.admin-page::-webkit-scrollbar-thumb:hover {
  background: rgba(143, 208, 174, 0.38);
}

/* 全站 .pg-shell 顶部那 74px 是给固定顶栏（60px）让位的，
   这里原先被覆写成 padding:0 18px，顶部留白被清零，标题正好被压在顶栏下面。
   现在显式还回顶部让位，并把底部留白收到一处统一管理。 */
.pg-shell {
  width: 100%;
  max-width: 900px;
  height: auto;
  min-height: 100%;
  margin: 0 auto;
  padding: 80px 22px 48px;
}

.pg-head {
  margin: 0 0 18px;
}

.pg-title {
  margin: 0;
  font-size: 22px;
  letter-spacing: 6px;
}

.pg-sub {
  margin: 8px 0 0;
  font-size: 12px;
  letter-spacing: 2px;
}

.ad-tabs {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 14px;
}

.ad-tab {
  position: relative;
  padding: 6px 16px;
  border-radius: 999px;
  border: 1px solid rgba(143, 208, 174, 0.28);
  background: rgba(143, 208, 174, 0.06);
  color: var(--c-text);
  font-size: 13px;
  cursor: pointer;
  transition: background 0.18s ease, color 0.18s ease, border-color 0.18s ease;
}

.ad-tab:hover {
  background: rgba(143, 208, 174, 0.16);
}

.ad-tab.on {
  background: var(--c-qinghe);
  border-color: var(--c-qinghe);
  color: #0b0e11;
  font-weight: 600;
}

.ad-badge {
  margin-left: 6px;
  padding: 0 6px;
  border-radius: 999px;
  background: #ff8f8f;
  color: #2a0d0d;
  font-size: 11px;
  line-height: 16px;
  display: inline-block;
}

.ad-toolbar {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
  margin-bottom: 12px;
}

.ad-input,
.ad-select {
  padding: 7px 11px;
  border-radius: 9px;
  border: 1px solid rgba(143, 208, 174, 0.22);
  background: rgba(11, 14, 17, 0.6);
  color: var(--c-text);
  font-size: 13px;
  font-family: inherit;
}

.ad-input {
  flex: 1;
  min-width: 180px;
}

.ad-input:focus,
.ad-select:focus {
  outline: none;
  border-color: rgba(143, 208, 174, 0.55);
}

.ad-error {
  margin: 0 0 10px;
  font-size: 12px;
  color: #ff8f8f;
}

/* 签到概览 */
.ad-stats {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 8px;
  margin-bottom: 12px;
}

.ad-stat {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 2px;
  padding: 12px 8px;
}

.ad-stat-num {
  font-size: 20px;
  font-weight: 600;
  color: var(--c-qinghe);
  line-height: 1.2;
}

.ad-stat-label {
  font-size: 11px;
  color: var(--c-dim);
  letter-spacing: 0.5px;
  white-space: nowrap;
}

/* 私信概览只有三张卡片，单独按三列排，避免第四列留空导致卡片偏窄 */
.ad-stats.three {
  grid-template-columns: repeat(3, minmax(0, 1fr));
}

@media (max-width: 560px) {
  .ad-stats {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
  .ad-stats.three {
    grid-template-columns: repeat(3, minmax(0, 1fr));
  }
}

.ad-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.ad-row {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 11px 14px;
}

/* 评论行内容较高，顶部对齐更好看 */
.ad-row-top {
  align-items: flex-start;
}

.ad-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.ad-line {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.ad-title {
  font-size: 14px;
  color: var(--c-text);
  text-decoration: none;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
  max-width: 100%;
}

.ad-title:hover {
  color: var(--c-qinghe);
}

.ad-title.plain {
  cursor: default;
}

.ad-link {
  color: var(--c-qinghe);
  text-decoration: none;
}

.ad-link:hover {
  text-decoration: underline;
}

/* 评论正文：最多三行，避免长评论把列表撑爆 */
.ad-content {
  margin: 2px 0 0;
  font-size: 13px;
  line-height: 1.7;
  color: var(--c-text);
  display: -webkit-box;
  -webkit-line-clamp: 3;
  -webkit-box-orient: vertical;
  overflow: hidden;
  word-break: break-word;
  white-space: pre-wrap;
}

.ad-meta {
  font-size: 12px;
  color: var(--c-dim);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.ad-tag {
  padding: 1px 7px;
  border-radius: 5px;
  font-size: 11px;
  border: 1px solid rgba(143, 208, 174, 0.3);
  color: var(--c-dim);
  white-space: nowrap;
}

.ad-tag.pub {
  color: var(--c-qinghe);
  border-color: rgba(143, 208, 174, 0.45);
}

.ad-tag.draft {
  color: #ffd479;
  border-color: rgba(255, 212, 121, 0.4);
}

.ad-tag.pin {
  color: #ff8f8f;
  border-color: rgba(255, 143, 143, 0.45);
}

.ad-tag.admin {
  color: var(--c-acid);
  border-color: rgba(217, 255, 77, 0.4);
}

/* 私信未读：比「已读」更醒目 */
.ad-tag.unread {
  color: #ffd479;
  border-color: rgba(255, 212, 121, 0.5);
  background: rgba(255, 212, 121, 0.08);
}

/* 对话框里的输入框占满整行，不参与工具栏的 flex:1 */
.ad-input.full {
  flex: none;
  width: 100%;
  min-width: 0;
  box-sizing: border-box;
  resize: vertical;
}

/* 编辑吧信息对话框 */
.ad-mask {
  position: fixed;
  inset: 0;
  z-index: var(--z-dialog);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 20px;
  background: rgba(5, 7, 10, 0.72);
  backdrop-filter: blur(4px);
}

.ad-dialog {
  width: min(420px, 100%);
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.ad-dialog-title {
  margin: 0 0 2px;
  font-size: 16px;
  letter-spacing: 2px;
}

.ad-dialog-actions {
  display: flex;
  gap: 8px;
  justify-content: flex-end;
}

.ad-dialog-actions .ad-cancel {
  color: var(--c-dim);
}

.ad-chip {
  padding: 1px 8px;
  border-radius: 999px;
  background: rgba(143, 208, 174, 0.12);
  color: var(--c-mint);
  font-size: 11px;
}

.ad-actions {
  display: flex;
  align-items: center;
  gap: 6px;
  flex-shrink: 0;
}

.ad-toast {
  position: fixed;
  left: 50%;
  bottom: 42px;
  transform: translateX(-50%);
  padding: 8px 18px;
  border-radius: 999px;
  background: rgba(11, 14, 17, 0.92);
  border: 1px solid rgba(143, 208, 174, 0.35);
  color: var(--c-text);
  font-size: 13px;
  z-index: var(--z-panel);
}

/* 窄屏：顶栏会换行变高，留白同步收一点；行内操作按钮换到下一行右侧，
   否则标题和按钮会挤在同一行互相压字。 */
@media (max-width: 700px) {
  .pg-shell {
    padding: 72px 14px 40px;
  }
  .pg-title {
    font-size: 20px;
    letter-spacing: 4px;
  }
  .ad-toolbar .ad-input {
    flex-basis: 100%;
  }
  .ad-row {
    flex-wrap: wrap;
  }
  .ad-actions {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>
