// Мост между игрой и Yandex Games SDK (https://yandex.ru/dev/games/doc/ru/).
// Java-код игры (YandexPlatform.java) зовёт только эти функции. Если SDK нет — например, игру открыли
// у себя в браузере для проверки — всё работает, просто без Яндекса: без рекламы и без облака.
window.nsYandex = (function () {
    var ysdk = null, player = null, saveTimer = null;
    // сохранения игры в localStorage: ключи "pref:nightshift:<файл>:<ключ>" (см. WebLauncher)
    var PREFIX = "pref:nightshift:";
    var CLOUD_KEY = "prefs";

    function snapshot() {
        var data = {};
        for (var i = 0; i < localStorage.length; i++) {
            var key = localStorage.key(i);
            if (key.indexOf(PREFIX) === 0) data[key] = localStorage.getItem(key);
        }
        return data;
    }

    // облачная копия заменяет локальную целиком: на другом устройстве игрок продолжит с того же места
    function restore(data) {
        if (!data) return;
        var old = [];
        for (var i = 0; i < localStorage.length; i++) {
            var key = localStorage.key(i);
            if (key.indexOf(PREFIX) === 0) old.push(key);
        }
        old.forEach(function (key) { localStorage.removeItem(key); });
        Object.keys(data).forEach(function (key) { localStorage.setItem(key, data[key]); });
    }

    return {
        // до запуска игры: подключиться к SDK и достать облачное сохранение
        init: function () {
            if (typeof YaGames === "undefined") return Promise.resolve();
            return YaGames.init().then(function (sdk) {
                ysdk = sdk;
                return sdk.getPlayer({ scopes: false }).then(function (p) {
                    player = p;
                    return p.getData([CLOUD_KEY]).then(function (data) { restore(data[CLOUD_KEY]); });
                });
            }).catch(function (e) { console.warn("Yandex SDK:", e); });
        },

        // 1 — телефон или планшет, 0 — компьютер, -1 — неизвестно (нет SDK)
        deviceType: function () {
            if (!ysdk) return -1;
            return ysdk.deviceInfo.isMobile() || ysdk.deviceInfo.isTablet() ? 1 : 0;
        },

        // язык игрока на Яндексе: "ru", "en", "tr"...
        lang: function () {
            return ysdk ? ysdk.environment.i18n.lang : null;
        },

        // игра загрузилась и готова: Яндекс убирает свой экран загрузки
        ready: function () {
            console.log("NightShift: game ready");
            if (ysdk && ysdk.features.LoadingAPI) ysdk.features.LoadingAPI.ready();
        },

        // игрок играет (true) или стоит в меню/на паузе (false)
        gameplay: function (playing) {
            if (!ysdk || !ysdk.features.GameplayAPI) return;
            if (playing) ysdk.features.GameplayAPI.start();
            else ysdk.features.GameplayAPI.stop();
        },

        // реклама между ночами. done() — когда её закрыли или она не показалась (Яндекс сам решает, как часто)
        adBreak: function (done) {
            if (!ysdk) { done(); return; }
            var finished = false;
            function finish() { if (!finished) { finished = true; done(); } }
            ysdk.adv.showFullscreenAdv({
                callbacks: {
                    onClose: finish,
                    onError: finish,
                    onOffline: finish
                }
            });
        },

        // игра сохранилась: через секунду отправляем копию в облако (несколько сохранений подряд — один запрос)
        save: function () {
            if (!player) return;
            clearTimeout(saveTimer);
            saveTimer = setTimeout(function () {
                var data = {};
                data[CLOUD_KEY] = snapshot();
                player.setData(data, true).catch(function (e) { console.warn("Cloud save:", e); });
            }, 1000);
        }
    };
})();
