import { describe, expect, it, vi } from 'vitest';
import { demoReply, demoTranslation, stopStream, mediaError } from '@/lib/nova-demo';
describe('NOVA truthful demos',()=>{
 it('labels chat as prewritten and not real AI in every language',()=>{expect(demoReply('en')).toContain('not an AI result');expect(demoReply('fa')).toContain('نه نتیجه هوش مصنوعی');expect(demoReply('de')).toContain('kein KI-Ergebnis');});
 it('only translates known local dictionary phrases',()=>{expect(demoTranslation('Hello','fa')).toBe('سلام');expect(demoTranslation('سلام','de')).toBe('Hallo');expect(demoTranslation('Guten Morgen','en')).toBe('Good morning');expect(demoTranslation('invent a translation','de')).toBeNull();});
 it('stops every media track rather than leaving background capture',()=>{const audio=vi.fn(),video=vi.fn();stopStream({getTracks:()=>[{stop:audio},{stop:video}]} as unknown as MediaStream);expect(audio).toHaveBeenCalledOnce();expect(video).toHaveBeenCalledOnce();});
 it('explains denied permission without pretending it succeeded',()=>{expect(mediaError(new DOMException('Denied','NotAllowedError'),'en')).toContain('Permission was not granted');});
});