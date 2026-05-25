<template>
  <div class="layout">
    <aside class="sidebar">
      <h2 class="logo">记账</h2>
      <nav>
        <router-link to="/">仪表盘</router-link>
        <router-link to="/transactions">交易记录</router-link>
        <router-link to="/analysis">趋势分析</router-link>
        <router-link to="/budget">预算管理</router-link>
        <router-link to="/categories">分类管理</router-link>
      </nav>
    </aside>
    <main class="content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
.layout { display: flex; min-height: 100vh; }
.sidebar {
  width: 220px; background: #2d3436; color: #fff; padding: 24px 0;
  display: flex; flex-direction: column;
}
.logo { padding: 0 20px 24px; font-size: 20px; }
nav a {
  display: block; padding: 12px 20px; color: #b2bec3; text-decoration: none;
  font-size: 15px; transition: 0.2s;
}
nav a:hover, nav a.router-link-active { color: #fff; background: rgba(255,255,255,0.1); }
.content { flex: 1; padding: 24px; overflow-y: auto; }
@media (max-width: 768px) {
  .layout { flex-direction: column; }
  .sidebar { width: 100%; flex-direction: row; overflow-x: auto; padding: 12px; }
  .sidebar nav { display: flex; }
  .logo { padding: 0 12px 0 0; font-size: 16px; }
  nav a { padding: 8px 12px; white-space: nowrap; }
}
</style>
