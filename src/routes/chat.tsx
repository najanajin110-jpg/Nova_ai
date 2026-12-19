import { createFileRoute } from '@tanstack/react-router';
import { ChatPage } from '@/components/nova-pages';
export const Route = createFileRoute('/chat')({
 head: () => ({meta:[{title:'AI Chat | NOVA AI'},{name:'description',content:'Explore NOVA AI ai chat: a Persian-first, multilingual demo companion with transparent permissions.'},{property:'og:title',content:'AI Chat | NOVA AI'},{property:'og:description',content:'Your digital companion. Clear demo experiences, on your terms.'},{property:'og:type',content:'website'},{name:'twitter:card',content:'summary_large_image'}]}),
 component: ChatPage,
});