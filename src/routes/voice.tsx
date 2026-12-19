import { createFileRoute } from '@tanstack/react-router';
import { VoicePage } from '@/components/nova-pages';
export const Route = createFileRoute('/voice')({
 head: () => ({meta:[{title:'Voice Assistant | NOVA AI'},{name:'description',content:'Explore NOVA AI voice assistant: a Persian-first, multilingual demo companion with transparent permissions.'},{property:'og:title',content:'Voice Assistant | NOVA AI'},{property:'og:description',content:'Your digital companion. Clear demo experiences, on your terms.'},{property:'og:type',content:'website'},{name:'twitter:card',content:'summary_large_image'}]}),
 component: VoicePage,
});