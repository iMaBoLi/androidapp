const { Telegraf } = require('telegraf');
const config = require('./config');

const bot = new Telegraf(config.BOT_TOKEN);

console.log('====================================');
console.log('🤖 Telegram File Storage Bot');
console.log('====================================\n');

console.log('📦 Loading core modules...');
require('./core/database');
require('./core/utils');
require('./core/session');

console.log('🔄 Loading handlers...');
require('./handlers/start')(bot);
require('./handlers/text')(bot);

console.log('🔌 Loading plugins...');
// لود همه پلاگین‌ها
try {
    require('./plugins/admin')(bot);
    console.log('✅ Admin plugin loaded');
    require('./plugins/files')(bot);
    console.log('✅ Files plugin loaded');
    require('./plugins/channels')(bot);
    console.log('✅ Channels plugin loaded');
    require('./plugins/ads')(bot);
    console.log('✅ Ads plugin loaded');
    require('./plugins/stats')(bot);
    console.log('✅ Stats plugin loaded');
    require('./plugins/reports')(bot);
    console.log('✅ Reports plugin loaded');
    require('./plugins/cleanup')(bot);
    console.log('✅ Cleanup plugin loaded');
    require('./plugins/invite')(bot);
    console.log('✅ Invite plugin loaded');
} catch (error) {
    console.error('❌ Error loading plugins:', error.message);
}

// Middleware برای لاگ همه پیام‌ها
bot.use(async (ctx, next) => {
    console.log(`📨 Update: ${ctx.updateType} | User: ${ctx.from?.id} | Text: ${ctx.message?.text || 'No text'}`);
    await next();
});

// هندلر خطا
bot.catch((err, ctx) => {
    console.error('❌ Bot error:', err);
    if (ctx.chat) {
        ctx.reply('⚠️ خطایی رخ داد! لطفا دوباره تلاش کنید.');
    }
});

// هندلر برای دستورات ناشناخته
bot.on('text', (ctx) => {
    if (ctx.message.text.startsWith('/')) {
        console.log(`⚠️ Unknown command: ${ctx.message.text}`);
        ctx.reply('❌ دستور نامعتبر! از /help استفاده کنید.');
    }
});

// کامند help عمومی
bot.command('help', (ctx) => {
    const helpText = `🎮 *دستورات ربات*\n\n` +
                    `🔸 *برای همه:*\n` +
                    `/start - شروع کار با ربات\n` +
                    `/help - نمایش راهنما\n` +
                    `/mystats - آمار شما\n` +
                    `/invite - دعوت دوستان\n\n` +
                    `🔸 *برای ادمین:*\n` +
                    `/panel - پنل مدیریت\n` +
                    `/stats - آمار ربات\n` +
                    `/broadcast - ارسال همگانی\n\n` +
                    `📤 *آپلود فایل:*\n` +
                    `فایل خود را ارسال کنید\n(فقط ادمین‌ها می‌توانند آپلود کنند)\n\n` +
                    `🔗 *دریافت فایل:*\n` +
                    `لینک را باز کنید یا\n/start کد_فایل`;
    
    ctx.reply(helpText);
});

// تست کامند
bot.command('test', (ctx) => {
    console.log('✅ Test command received');
    ctx.reply('✅ ربات فعال است! همه چیز اوکی.');
});

bot.launch()
    .then(() => {
        console.log('\n🚀 Bot started successfully!');
        console.log(`🤖 Bot: @${bot.botInfo.username}`);
        console.log('📊 Test commands:');
        console.log('  /test - تست ربات');
        console.log('  /help - راهنما');
        console.log('  /panel - پنل ادمین');
        console.log('\n👨‍💻 Send a file to upload');
        console.log('====================================\n');
    })
    .catch(err => {
        console.error('❌ Failed to start bot:', err);
        process.exit(1);
    });

process.once('SIGINT', () => bot.stop('SIGINT'));
process.once('SIGTERM', () => bot.stop('SIGTERM'));
