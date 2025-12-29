const dbs = require('../core/database');
const utils = require('../core/utils');
const session = require('../core/session');
const config = require('../config');

module.exports = function(bot) {
    bot.command('panel', (ctx) => {
        if (!utils.isAdmin(ctx.from.id)) return;
        
        dbs.files.count({}, (err, fileCount) => {
            dbs.users.count({}, (err, userCount) => {
                ctx.reply(`Admin Panel\n\nFiles: ${fileCount}\nUsers: ${userCount}\nDelete Time: ${config.DELETE_TIME/1000}s`, {
                    reply_markup: {
                        inline_keyboard: [
                            [{ text: '📊 Statistics', callback_data: 'stats_panel' }, { text: '⚙️ Settings', callback_data: 'settings_panel' }],
                            [{ text: '📢 Ads', callback_data: 'ads_panel' }, { text: '👥 Channels', callback_data: 'channels_panel' }],
                            [{ text: '📈 Reports', callback_data: 'reports_panel' }, { text: '🗑 Cleanup', callback_data: 'cleanup_panel' }]
                        ]
                    }
                });
            });
        });
    });

    bot.action('settings_panel', (ctx) => {
        ctx.editMessageText(`Settings\n\nDelete Time: ${config.DELETE_TIME/1000}s\nMax File Size: ${config.MAX_FILE_SIZE}MB\n\nSelect:`, {
            reply_markup: {
                inline_keyboard: [
                    [{ text: '⏱ Delete Time', callback_data: 'set_delete_time' }, { text: '📏 File Size', callback_data: 'set_file_size' }],
                    [{ text: '🔙 Back', callback_data: 'back_to_panel' }]
                ]
            }
        });
    });

    bot.action('set_delete_time', (ctx) => {
        session.setSession(ctx.from.id, { waitingForDeleteTime: true });
        ctx.editMessageText('Enter delete time in seconds (min 5):\n\n/cancel to cancel');
    });

    bot.action('set_file_size', (ctx) => {
        session.setSession(ctx.from.id, { waitingForFileSize: true });
        ctx.editMessageText('Enter max file size in MB (min 1):\n\n/cancel to cancel');
    });

    bot.action('channels_panel', (ctx) => {
        dbs.channels.find({}, (err, channels) => {
            let text = 'Channels:\n\n';
            if (channels.length === 0) {
                text += 'No channels added.\nUse "Add Channel" button.';
            } else {
                channels.forEach((ch, i) => {
                    text += `${i+1}. ${ch.title || ch.chat_id}\nID: ${ch.chat_id}\n\n`;
                });
            }
            
            const buttons = channels.map(ch => [
                { text: `Remove ${ch.title || 'Channel'}`, callback_data: `remove_ch_${ch.chat_id}` }
            ]);
            buttons.push([
                { text: '➕ Add Channel', callback_data: 'add_channel' },
                { text: '🔙 Back', callback_data: 'back_to_panel' }
            ]);
            
            ctx.editMessageText(text, {
                reply_markup: { inline_keyboard: buttons }
            });
        });
    });

    bot.action('add_channel', (ctx) => {
        session.setSession(ctx.from.id, { waitingForChannel: true });
        ctx.editMessageText('Send channel ID (e.g., -1001234567890) or forward a message:\n\n/cancel to cancel');
    });

    bot.action('ads_panel', (ctx) => {
        dbs.ads.findOne({}, (err, ad) => {
            let text = 'Advertisement\n\n';
            if (ad) {
                text += 'Ad is set.\nTo update, send new content.';
            } else {
                text += 'No ad set.\nTo set, send any message.';
            }
            
            const buttons = [
                [{ text: '📤 Set Ad', callback_data: 'set_ad' }]
            ];
            if (ad) {
                buttons[0].push({ text: '🗑 Remove Ad', callback_data: 'remove_ad' });
            }
            buttons.push([{ text: '🔙 Back', callback_data: 'back_to_panel' }]);
            
            ctx.editMessageText(text, {
                reply_markup: { inline_keyboard: buttons }
            });
        });
    });

    bot.action('set_ad', (ctx) => {
        session.setSession(ctx.from.id, { waitingForAd: true });
        ctx.editMessageText('Send ad content (text, photo, etc.):\n\n/cancel to cancel');
    });

    bot.action('remove_ad', (ctx) => {
        dbs.ads.remove({}, { multi: true }, () => {
            ctx.answerCbQuery('Ad removed!');
            bot.action('ads_panel')(ctx);
        });
    });

    bot.action(/remove_ch_(.+)/, (ctx) => {
        const chatId = ctx.match[1];
        dbs.channels.remove({ chat_id: chatId }, {}, () => {
            ctx.answerCbQuery('Channel removed');
            bot.action('channels_panel')(ctx);
        });
    });

    bot.action('back_to_panel', (ctx) => {
        bot.command('panel')(ctx);
    });
};
