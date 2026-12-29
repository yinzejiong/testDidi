import { createRouter, createWebHistory } from 'vue-router'
import WorkbenchView from '../views/WorkbenchView.vue'
import HistoryDetailView from '../views/HistoryDetailView.vue'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'workbench',
      component: WorkbenchView,
      meta: { title: '工作台' }
    },
    {
      path: '/history/:id',
      name: 'history-detail',
      component: HistoryDetailView,
      meta: { title: '历史详情' }
    },
    {
      path: '/:pathMatch(.*)*',
      redirect: '/'
    }
  ]
})

router.afterEach((to) => {
  document.title = `${String(to.meta.title ?? '工作台')} - CSV 数据校验台`
})

export default router
