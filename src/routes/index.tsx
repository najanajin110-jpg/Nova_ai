import { createFileRoute } from '@tanstack/react-router';
import { Dashboard } from '@/components/nova-pages';
export const Route = createFileRoute('/')({
 head: () => ({meta:[{title:'Dashboard | NOVA AI'},{name:'description',content:'Explore NOVA AI dashboard: a Persian-first, multilingual demo companion with transparent permissions.'},{property:'og:title',content:'Dashboard | NOVA AI'},{property:'og:description',content:'Your digital companion. Clear demo experiences, on your terms.'},{property:'og:type',content:'website'},{name:'twitter:card',content:'summary_large_image'}]}),
 component: Dashboard,
});