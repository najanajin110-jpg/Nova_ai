import { createFileRoute } from '@tanstack/react-router';
import { SettingsPage } from '@/components/nova-pages';
export const Route = createFileRoute('/settings')({
 head: () => ({meta:[{title:'Privacy & Settings | NOVA AI'},{name:'description',content:'Explore NOVA AI privacy & settings: a Persian-first, multilingual demo companion with transparent permissions.'},{property:'og:title',content:'Privacy & Settings | NOVA AI'},{property:'og:description',content:'Your digital companion. Clear demo experiences, on your terms.'},{property:'og:type',content:'website'},{name:'twitter:card',content:'summary_large_image'}]}),
 component: SettingsPage,
});