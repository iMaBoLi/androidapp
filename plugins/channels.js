const dbs = require('../core/database');
const utils = require('../core/utils');
const session = require('../core/session');

module.exports = function(bot) {
    bot.on('forward_date', async (ctx) => {
        const userId = ctx.from.id;
        const userSession = session.getSession(userId);
        
        if (userSession.waitingForChannel && utils.isAdmin(userId)) {
            try {
                const chat = await ctx.telegram.getChat(ctx.message.forward_from_chat.id);
                
                if (!['channel', 'supergroup'].includes(chat.type)) {
                    return ctx.reply('Please forward from a channel or supergroup.');
                }
                
                let inviteLink = '';
                try {
                    const invite = await ctx.telegram.createChatInviteLink(chat.id, {
                        member_limit: 1,
                        expire_date: Math.floor(Date.now()/1000) + 86400
                    });
                    inviteLink = invite.invite_link;
                } catch (e) {}
                
                dbs.channels.insert({
                    chat_id: chat.id,
                    title: chat.title,
                    username: chat.username,
                    invite_link: inviteLink,
                    added_at: Date.now(),
                    added_by: userId
                });
                
                ctx.reply(`Channel "${chat.title}" added successfully!`);
                session.clearSession(userId);
                
            } catch (error) {
                ctx.reply('Error adding channel. Make sure bot is admin.');
            }
        }
    });
    
    bot.action('verify_channels', async (ctx) => {
        const userId = ctx.from.id;
        const channels = await new Promise((resolve) => {
            dbs.channels.find({}, (err, docs) => resolve(docs || []));
        });
        
        let text = 'Channel Verification\n\n';
        let allJoined = true;
        
        for (const channel of channels) {
            try {
                const member = await ctx.telegram.getChatMember(channel.chat_id, userId);
                const status = member.status;
                const joined = !['left', 'kicked'].includes(status);
                
                text += `${channel.title || channel.chat_id}: ${joined ? '✅ Joined' : '❌ Not Joined'}\n`;
                
                if (!joined) allJoined = false;
                
            } catch (error) {
                text += `${channel.chat_id}: ❌ Error\n`;
                allJoined = false;
            }
        }
        
        if (allJoined) {
            text += '\n✅ You have joined all required channels!';
        } else {
            text += '\n❌ Please join all channels above.';
        }
        
        ctx.editMessageText(text);
    });
};
