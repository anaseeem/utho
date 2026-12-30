import asyncio, os, ssl, sys
import edge_tts
proxy=os.environ.get('https_proxy') or None
phrases={
 'ready':'Ready. Get in position.',
 'three':'Three','two':'Two','one':'One','go':'Go!',
 'stop_rest':'Stop. Rest now. Shake it out.',
 'rest_over':'Rest over. Start again.',
 'halfway':'Halfway there. Keep going.',
 'last':'Last one. Finish strong.',
 'set_done':'Set done. Nice work.',
 'workout_done':'Workout complete. You did it, Nasu.',
 'squeeze':'Squeeze and lift.','relax':'Relax. Let go.',
 'breathe_in':'Breathe in.','breathe_out':'Breathe out slowly.',
 'ten_seconds':'Ten seconds left.',
}
for i in range(1,31): phrases[f'n{i}']=str(i)
async def main():
    for name,text in phrases.items():
        out=os.path.join(os.path.dirname(__file__),'..','app','src','main','res','raw',name+'.mp3')
        os.makedirs(os.path.dirname(out),exist_ok=True)
        if os.path.exists(out) and os.path.getsize(out)>1000: continue
        c=edge_tts.Communicate(text,'en-US-ChristopherNeural',rate='-5%',proxy=proxy)
        await c.save(out)
        print(name, os.path.getsize(out))
asyncio.run(main())
