import { createFileRoute } from '@tanstack/react-router';
import { TranslatorPage } from '@/components/nova-pages';
export const Route = createFileRoute('/translator')({
 head: () => ({meta:[{title:'Translator | NOVA AI'},{name:'description',content:'Explore NOVA AI translator: a Persian-first, multilingual demo companion with transparent permissions.'},{property:'og:title',content:'Translator | NOVA AI'},{property:'og:description',content:'Your digital companion. Clear demo experiences, on your terms.'},{property:'og:type',content:'website'},{name:'twitter:card',content:'summary_large_image'}]}),
 component: TranslatorPage,
});