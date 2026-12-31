import { createRouter, createWebHistory } from 'vue-router'
import { useUserStore } from '../stores/userStore'

const router = createRouter({
  history: createWebHistory(),
  routes: [
    {
      path: '/',
      name: 'Login',
      component: () => import('../views/Login.vue'),
    },
    {
      path: '/chat',
      name: 'Chat',
      component: () => import('../views/ChatList.vue'),
    },
    {
      path: '/friends',
      name: 'Friends',
      component: () => import('../views/FriendList.vue'),
    },
  ],
})

router.beforeEach(async (to, _from, next) => {
  const userStore = useUserStore()
  if (userStore.token && !userStore.user) {
    await userStore.fetchMe()
  }
  const isLoggedIn = userStore.isLoggedIn

  if (['Chat', 'Friends'].includes(to.name as string) && !isLoggedIn) {
    next({ name: 'Login' })
  } else if (to.name === 'Login' && isLoggedIn) {
    next({ name: 'Chat' })
  } else {
    next()
  }
})

export default router
