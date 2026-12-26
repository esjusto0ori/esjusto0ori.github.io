/* esjusto0ori: nhận ẢNH / FILE chia sẻ từ app khác (Web Share Target, POST).
   Lưu tạm vào bộ nhớ đệm 'esj-share' trên máy, rồi mở app với ?share=1 để bạn chọn nơi lưu.
   Không gửi đi đâu. App đọc xong thì xóa. */
self.addEventListener('fetch', event => {
  const req = event.request;
  if (req.method !== 'POST') return;
  const url = new URL(req.url);
  if (url.origin !== self.location.origin || url.pathname !== '/share-in') return;
  event.respondWith((async () => {
    try {
      const fd = await req.formData();
      const c = await caches.open('esj-share');
      for (const k of await c.keys()) await c.delete(k);
      const meta = { at: Date.now(), title: String(fd.get('title') || '').slice(0, 300), text: String(fd.get('text') || '').slice(0, 20000), url: String(fd.get('url') || '').slice(0, 4000), files: [] };
      const files = fd.getAll('files').filter(f => f && typeof f === 'object' && typeof f.size === 'number' && f.size > 0).slice(0, 20);
      for (let i = 0; i < files.length; i++) {
        const f = files[i];
        await c.put('/share-file/' + i, new Response(f, { headers: { 'Content-Type': f.type || 'application/octet-stream' } }));
        meta.files.push({ i, name: String(f.name || 'file').slice(0, 200), type: String(f.type || '').slice(0, 100), size: f.size });
      }
      await c.put('/share-meta', new Response(JSON.stringify(meta), { headers: { 'Content-Type': 'application/json' } }));
      return Response.redirect('/?share=1', 303);
    } catch (e) {
      return Response.redirect('/?share=err', 303);
    }
  })());
});
