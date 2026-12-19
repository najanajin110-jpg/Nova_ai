import { createFileRoute } from '@tanstack/react-router';
import { CameraPage } from '@/components/nova-pages';
export const Route = createFileRoute('/camera')({
 head: () => ({meta:[{title:'Visual Assistant | NOVA AI'},{name:'description',content:'Explore NOVA AI visual assistant: a Persian-first, multilingual demo companion with transparent permissions.'},{property:'og:title',content:'Visual Assistant | NOVA AI'},{property:'og:description',content:'Your digital companion. Clear demo experiences, on your terms.'},{property:'og:type',content:'website'},{name:'twitter:card',content:'summary_large_image'}]}),
 component: CameraPage,
});