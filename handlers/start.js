const dbs = require('../core/database');
const utils = require('../core/utils');
const session = require('../core/session');
const config = require('../config');

async function checkChannelJoin(bot, userId) {
    const channels = await new Promise((resolve) => {
        dbs.channels.find({}, (err, docs) => resolve(docs || []));
    });
    
    for (const channel of channels) {
        try {
            const member = await bot.telegram.getChatMember(channel.chat_id, userId);
            if (['left', 'kicked'].includes(member.status)) {
                return false;
            }
        } catch (error) {
            return false;
        }
    }
    return true;
}

module.exports = function(bot) {
    bot.start(async (ctx) => {
        const userId = ctx.from.id;
        const payload = ctx.startPayload;
        
        dbs.users.update({ user_id: userId }, {
            $set: {
                user_id: userId,
                username: ctx.from.username,
                first_name: ctx.from.first_name,
                last_name: ctx.from.last_name || '',
                last_seen: Date.now()
            }
        }, { upsert: true });
        
        if (payload) {
            if (payload.startsWith('ref_')) {
                const inviter = payload.replace('ref_', '');
                if (inviter !== userId.toString()) {
                    dbs.users.update({ user_id: userId }, {
                        $set: { referred_by: inviter }
                    }, { upsert: true });
                }
                return ctx.reply('Welcome! Referral system activated.');
            }
            
            const code = payload;
            dbs.files.findOne({ code }, async (err, file) => {
                if (err || !file) {
                    return ctx.reply('File not found or expired.');
                }
                
                const canJoin = await checkChannelJoin(bot, userId);
                if (!canJoin) {
                    const channels = await new Promise((resolve) => {
                        dbs.channels.find({}, (err, docs) => resolve(docs || []));
                    });
                    
                    const buttons = channels.map(channel => [
                        { text: `Join ${channel.title || 'Channel'}`, url: channel.invite_link || `https://t.me/${channel.username || channel.chat_id}` }
                    ]);
                    
                    return ctx.reply('Please join required channels first:', {
                        reply_markup: {
                            inline_keyboard: buttons
                        }
                    });
                }
                
                try {
                    const sent = await ctx.telegram.copyMessage(
                        ctx.chat.id,
                        file.chat_id,
                        file.message_id
                    );
                    
                    dbs.files.update({ code }, { $inc: { downloads: 1 } });
                    ctx.reply(`File sent! Will delete in ${config.DELETE_TIME/1000}s.`);
                    
                    setTimeout(() => {
                        ctx.telegram.deleteMessage(ctx.chat.id, sent.message_id).catch(() => {});
                    }, config.DELETE_TIME);
                    
                } catch (error) {
                    ctx.reply('Error sending file.');
                }
            });
        } else {
            ctx.reply('Welcome to File Storage Bot! Send me a file.');
        }
    });
};
