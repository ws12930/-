/**
 * 黑名单接口封装。
 * - 关键词黑名单：仅管理员可用（后端 @RequireAdmin 把关）
 * - 用户拉黑：登录用户可用，双向生效
 */
import { SESSION_TOKEN_KEY } from '../utils/constants'
import { handleBanned, isBanned } from '../utils/session'

const BASE = '/api'

function getToken() {
  return localStorage.getItem(SESSION_TOKEN_KEY) || ''
}

function authHeaders() {
  const token = getToken()
  return token ? { Authorization: 'Bearer ' + token } : {}
}

async function request(path, { method = 'GET', body } = {}) {
  let res
  try {
    res = await fetch(BASE + path, {
      method,
      headers: {
        'Content-Type': 'application/json',
        ...authHeaders()
      },
      body: body ? JSON.stringify(body) : undefined
    })
  } catch (e) {
    throw new Error('无法连接后端服务，请确认博客后端已启动（端口 8081）')
  }

  let data = null
  try {
    data = await res.json()
  } catch (e) {
    throw new Error('后端返回内容无法解析')
  }

  // 账号被封禁（40301）：清登录态并弹窗
  if (isBanned(data)) handleBanned(data.message)

  if (!res.ok || data.code !== 0) {
    throw new Error(data.message || '请求失败，请稍后重试')
  }
  return data
}

/* ==================== 关键词黑名单（管理员） ==================== */

/** 全部关键词 */
export function listKeywords() {
  return request('/admin/keywords')
}

/** 新增关键词 */
export function addKeyword(word) {
  return request('/admin/keywords', { method: 'POST', body: { word } })
}

/** 启用 / 停用关键词：status 1 启用 / 0 停用 */
export function setKeywordStatus(id, status) {
  return request(`/admin/keywords/${id}/status?status=${status}`, { method: 'PUT' })
}

/** 删除关键词 */
export function deleteKeyword(id) {
  return request(`/admin/keywords/${id}`, { method: 'DELETE' })
}

/* ==================== 用户拉黑 ==================== */

/** 我的黑名单 */
export function listBlockedUsers() {
  return request('/blacklist/users')
}

/** 我与某用户的拉黑状态 */
export function getBlockState(userId) {
  return request(`/blacklist/users/${userId}/status`)
}

/** 拉黑某用户 */
export function blockUser(userId) {
  return request(`/blacklist/users/${userId}`, { method: 'POST' })
}

/** 解除拉黑 */
export function unblockUser(userId) {
  return request(`/blacklist/users/${userId}`, { method: 'DELETE' })
}
