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
                return ctx.reply('✨ **Welcome!**\n\n🎁 You have been successfully invited. The referral system is now active for your account!', {
                    parse_mode: 'Markdown'
                });
            }
            
            const code = payload;
            dbs.files.findOne({ code }, async (err, file) => {
                if (err || !file) {
                    return ctx.reply('⚠️ **File Not Found!**\n\n❌ The file you are looking for does not exist or has been removed from our servers.', {
                        parse_mode: 'Markdown'
                    });
                }
                
                const canJoin = await checkChannelJoin(bot, userId);
                if (!canJoin) {
                    const channels = await new Promise((resolve) => {
                        dbs.channels.find({}, (err, docs) => resolve(docs || []));
                    });
                    
                    const buttons = channels.map(channel => [
                        { text: `📢 Join ${channel.title || 'Required Channel'}`, url: channel.invite_link || `https://t.me/${channel.username || channel.chat_id}` }
                    ]);
                    
                    return ctx.reply('🔒 **Access Restricted!**\n\nTo download this file, you must first join our official channels. Once you have joined, click the file link again:\n\n👇 **Join the channels below:**', {
                        parse_mode: 'Markdown',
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
                    
                    ctx.reply(`✅ **File Prepared Successfully!**\n\n⏱ Due to security and copyright policies, this file will be automatically deleted in **${config.DELETE_TIME/1000} seconds**.\n\n📥 Please **Save to Downloads** or **Forward** it immediately.`, {
                        parse_mode: 'Markdown'
                    });
                    
                    setTimeout(() => {
                        ctx.telegram.deleteMessage(ctx.chat.id, sent.message_id).catch(() => {});
                    }, config.DELETE_TIME);
                    
                } catch (error) {
                    ctx.reply('❌ **Transfer Error!**\n\nSomething went wrong while sending the file. Please try again in a few moments.', {
                        parse_mode: 'Markdown'
                    });
                }
            });
        } else {
            ctx.reply(`👋 **Hello ${ctx.from.first_name}!**\n\nWelcome to our **High-Speed File Storage Bot**.\n\n🚀 **Features:**\n🔹 Secure Cloud Storage\n🔹 Instant File Sharing\n🔹 Referral Rewards\n\n📤 **Want to store a file?** Just send any file (Video, Document, or Photo) directly to this chat!`, {
                parse_mode: 'Markdown'
            });
        }
    });
};
