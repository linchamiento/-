import { ElMessage } from 'element-plus/es/components/message/index'; import { ElMessageBox } from 'element-plus/es/components/message-box/index'
import type { Router } from 'vue-router'
import { hasCreationContent, type CreationTransfer } from '../data/creation-presets'

let opening = false

export async function openCreation(router: Router, transfer: CreationTransfer) {
  if (opening) return
  opening = true
  try {
    if (transfer.kind === 'template' && hasCreationContent(localStorage.getItem('shengxu-draft'))) {
      try {
        await ElMessageBox.confirm('使用此模板会替换当前草稿，并清除旧的歌词、音频来源和高级设置。是否继续？', '替换创作草稿', {
          confirmButtonText: '使用模板', cancelButtonText: '保留草稿', type: 'warning',
        })
      } catch { return }
    }
    sessionStorage.setItem('shengxu-template', JSON.stringify(transfer))
    const failure = await router.push('/create')
    if (failure) sessionStorage.removeItem('shengxu-template')
  } catch {
    ElMessage.error('无法带入创作，请检查浏览器存储权限后重试')
  } finally { opening = false }
}
