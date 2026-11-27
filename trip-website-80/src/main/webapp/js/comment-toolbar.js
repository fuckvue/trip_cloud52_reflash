/**
 * 评论框增强：表情包 + 插入图片
 *
 * 用法：在详情页底部加一行
 *   <script src="/js/comment-toolbar.js"></script>
 *
 * 它会给 #commentContent 这个 textarea 上方插入一条工具栏：
 *   [😊 表情] [🖼 图片]
 * 表情插入的是 Unicode 字符；图片走评论服务的 /comments/upload 上传，
 * 插入的是 <img> 标签（评论内容用 v-html 渲染，所以能直接显示）。
 */
(function () {
    'use strict';

    var EMOJIS = [
        '😀', '😄', '😁', '😆', '😅', '😂', '🤣', '😊', '😇', '🙂',
        '😉', '😍', '🥰', '😘', '😋', '😜', '🤪', '😎', '🤩', '🥳',
        '😏', '😴', '🤔', '🤨', '😐', '😑', '😶', '🙄', '😬', '😮',
        '😲', '🥺', '😢', '😭', '😤', '😡', '🤯', '😱', '😨', '😰',
        '👍', '👎', '👏', '🙌', '🙏', '💪', '🤝', '✌️', '👌', '🤙',
        '❤️', '🧡', '💛', '💚', '💙', '💜', '💔', '💯', '✨', '🔥',
        '🎉', '🎊', '🌹', '🌸', '🌴', '🌈', '☀️', '🌊', '⛰️', '🏖️',
        '✈️', '🚗', '🚄', '🏨', '🍜', '🍲', '🍡', '🧋', '☕', '🍺'
    ];

    var CSS = '' +
        '.ctb-bar{display:flex;align-items:center;gap:8px;margin:6px 0 8px;font-size:13px;position:relative;' +
        'flex-wrap:wrap;z-index:50}' +
        '.ctb-bar .ctb-btn{display:inline-flex;align-items:center;gap:4px;padding:4px 12px;border:1px solid #e6e6e6;' +
        'border-radius:16px;background:#fff;color:#555;cursor:pointer;user-select:none;transition:.15s;' +
        'font-size:13px;line-height:20px;height:auto;width:auto;box-shadow:none}' +
        '.ctb-bar .ctb-btn:hover{border-color:#ff9d00;color:#ff9d00;background:#fffaf0}' +
        '.ctb-bar .ctb-btn.busy{opacity:.6;cursor:wait}' +
        '.ctb-hint{color:#bbb;font-size:12px;margin-left:auto}' +
        '.ctb-bar .ctb-panel{position:absolute;top:34px;left:0;z-index:9999;width:352px;padding:8px;' +
        'background:#fff;border:1px solid #eee;border-radius:10px;box-shadow:0 6px 24px rgba(0,0,0,.12);' +
        'display:none;box-sizing:border-box;max-height:220px;overflow-y:auto}' +
        '.ctb-bar .ctb-panel.show{display:grid !important;grid-template-columns:repeat(10,32px) !important;' +
        'grid-auto-rows:32px;gap:2px;justify-content:center}' +
        '.ctb-bar .ctb-emoji{display:inline-flex !important;align-items:center;justify-content:center;' +
        'border:0 !important;background:transparent !important;box-shadow:none !important;' +
        'font-size:19px !important;line-height:1 !important;padding:0 !important;margin:0 !important;' +
        'width:32px !important;height:32px !important;min-width:0 !important;cursor:pointer;border-radius:6px}' +
        '.ctb-bar .ctb-emoji:hover{background:#fff3d6 !important;transform:scale(1.12)}' +
        '.ctb-preview{display:flex;flex-wrap:wrap;gap:8px;margin:6px 0 0;width:100%}' +
        '.ctb-preview img{width:64px;height:64px;object-fit:cover;border-radius:8px;border:1px solid #eee}' +
        '.cmt-img{max-width:100%;border-radius:8px;margin:6px 0;display:block}';

    function insertAtCursor(el, text) {
        var start = typeof el.selectionStart === 'number' ? el.selectionStart : el.value.length;
        var end = typeof el.selectionEnd === 'number' ? el.selectionEnd : el.value.length;
        el.value = el.value.slice(0, start) + text + el.value.slice(end);
        var pos = start + text.length;
        el.focus();
        try {
            el.setSelectionRange(pos, pos);
        } catch (e) {
            // 某些浏览器对 textarea 的 setSelectionRange 有限制，忽略
        }
        // 触发一次 input，方便页面其它逻辑感知
        el.dispatchEvent(new Event('input', {bubbles: true}));
    }

    /** 压缩图片，避免把原图直接塞进评论 */
    function compressImage(file, maxWidth, quality) {
        return new Promise(function (resolve) {
            if (file.type === 'image/gif') {
                resolve(file);
                return;
            }
            var url = URL.createObjectURL(file);
            var img = new Image();
            img.onload = function () {
                URL.revokeObjectURL(url);
                var w = img.width;
                var h = img.height;
                if (w > maxWidth) {
                    h = Math.round(h * maxWidth / w);
                    w = maxWidth;
                }
                var canvas = document.createElement('canvas');
                canvas.width = w;
                canvas.height = h;
                canvas.getContext('2d').drawImage(img, 0, 0, w, h);
                canvas.toBlob(function (blob) {
                    resolve(blob || file);
                }, 'image/jpeg', quality);
            };
            img.onerror = function () {
                URL.revokeObjectURL(url);
                resolve(file);
            };
            img.src = url;
        });
    }

    function gatewayBase() {
        // common.js 里定义了 getServiceUrl，页面都在 80 端口，接口在 9999
        if (typeof getServiceUrl === 'function') {
            return getServiceUrl('comment');
        }
        return 'http://localhost:9999/comment';
    }

    function buildToolbar(textarea) {
        var bar = document.createElement('div');
        bar.className = 'ctb-bar';
        bar.innerHTML =
            '<span class="ctb-btn" data-act="emoji">😊 表情</span>' +
            '<span class="ctb-btn" data-act="image">🖼 图片</span>' +
            '<span class="ctb-hint">支持表情和图片，图片单张不超过 5MB</span>' +
            '<div class="ctb-panel"></div>' +
            '<input type="file" accept="image/*" style="display:none">';

        var panel = bar.querySelector('.ctb-panel');
        EMOJIS.forEach(function (e) {
            // 用 span 而不是 button：站点全局样式会把 button 拉成橙色通栏
            var b = document.createElement('span');
            b.className = 'ctb-emoji';
            b.textContent = e;
            b.addEventListener('click', function () {
                insertAtCursor(textarea, e);
            });
            panel.appendChild(b);
        });

        var fileInput = bar.querySelector('input[type=file]');

        bar.querySelector('[data-act=emoji]').addEventListener('click', function (ev) {
            ev.stopPropagation();
            panel.classList.toggle('show');
        });
        bar.querySelector('[data-act=image]').addEventListener('click', function () {
            fileInput.click();
        });
        panel.addEventListener('click', function (ev) {
            ev.stopPropagation();
        });
        document.addEventListener('click', function () {
            panel.classList.remove('show');
        });

        fileInput.addEventListener('change', function () {
            var file = fileInput.files && fileInput.files[0];
            fileInput.value = '';
            if (!file) {
                return;
            }
            var btn = bar.querySelector('[data-act=image]');
            btn.classList.add('busy');
            btn.textContent = '上传中…';

            compressImage(file, 1000, 0.82).then(function (blob) {
                var fd = new FormData();
                fd.append('file', blob, (file.name || 'image') .replace(/\.[^.]+$/, '') + '.jpg');
                return fetch(gatewayBase() + '/comments/upload', {
                    method: 'POST',
                    body: fd
                }).then(function (r) {
                    return r.json();
                });
            }).then(function (res) {
                if (!res || res.code !== 200) {
                    if (typeof popup === 'function') {
                        popup((res && res.msg) || '图片上传失败');
                    } else {
                        alert((res && res.msg) || '图片上传失败');
                    }
                    return;
                }
                var abs = gatewayBase() + res.data.url;
                insertAtCursor(textarea,
                    '<img class="cmt-img" src="' + abs + '" alt="评论图片">');
                var preview = bar.querySelector('.ctb-preview');
                if (!preview) {
                    preview = document.createElement('div');
                    preview.className = 'ctb-preview';
                    bar.appendChild(preview);
                }
                var thumb = document.createElement('img');
                thumb.src = abs;
                preview.appendChild(thumb);
            }).catch(function (err) {
                if (typeof popup === 'function') {
                    popup('图片上传失败：' + err.message);
                } else {
                    alert('图片上传失败：' + err.message);
                }
            }).then(function () {
                btn.classList.remove('busy');
                btn.textContent = '🖼 图片';
            });
        });

        return bar;
    }

    function init() {
        // 游记详情用 #commentContent，攻略详情用 #content（class _j_comment_content）
        var textarea = document.getElementById('commentContent')
            || document.querySelector('._j_comment_content')
            || document.getElementById('content');
        if (!textarea || textarea.tagName !== 'TEXTAREA' || textarea.dataset.ctbReady === '1') {
            return;
        }
        textarea.dataset.ctbReady = '1';

        if (!document.getElementById('ctb-style')) {
            var style = document.createElement('style');
            style.id = 'ctb-style';
            style.textContent = CSS;
            document.head.appendChild(style);
        }

        // 老模板的表情按钮插入的是 (表情名) 纯文本，会和这里冲突，先藏起来
        var legacy = document.querySelector('.reply-choice');
        if (legacy) {
            legacy.style.display = 'none';
        }

        var bar = buildToolbar(textarea);
        // 放在输入框正上方
        textarea.parentNode.insertBefore(bar, textarea);
    }

    if (document.readyState === 'loading') {
        document.addEventListener('DOMContentLoaded', init);
    } else {
        init();
    }

    // 详情页是 Vue 渲染的，评论框可能在异步渲染后才有，兜底再试几次
    var tries = 0;
    var timer = setInterval(function () {
        init();
        if (document.getElementById('commentContent') || ++tries > 40) {
            clearInterval(timer);
        }
    }, 500);
})();
