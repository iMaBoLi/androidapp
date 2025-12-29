const dbs = require('../core/database');

module.exports = function(bot) {
    bot.command('invite', (ctx) => {
        const userId = ctx.from.id;
        const refLink = `https://t.me/${ctx.botInfo.username}?start=ref_${userId}`;
        
        dbs.users.findOne({ user_id: userId }, (err, user) => {
            let referredCount = 0;
            if (user && user.referred_by) {
                dbs.users.count({ referred_by: userId.toString() }, (err, count) => {
                    referredCount = count;
                    sendInviteMessage(ctx, refLink, referredCount);
                });
            } else {
                sendInviteMessage(ctx, refLink, referredCount);
            }
        });
    });
    
    function sendInviteMessage(ctx, refLink, referredCount) {
        const text = `👥 Invite Friends\n\n` +
                    `Your referral link:\n${refLink}\n\n` +
                    `Friends invited: ${referredCount}\n\n` +
                    `Share this link with friends to invite them!`;
        
        ctx.reply(text, {
            reply_markup: {
                inline_keyboard: [
                    [{ text: '📤 Share Link', url: `https://t.me/share/url?url=${encodeURIComponent(refLink)}&text=Join%20this%20awesome%20bot!` }],
                    [{ text: '🎁 Check Rewards', callback_data: 'check_rewards' }]
                ]
            }
        });
    }
    
    bot.action('check_rewards', (ctx) => {
        const userId = ctx.from.id;
        
        dbs.users.count({ referred_by: userId.toString() }, (err, count) => {
            const rewards = [
                { count: 1, reward: '🥉 Bronze Badge' },
                { count: 5, reward: '🥈 Silver Badge' },
                { count: 10, reward: '🥇 Gold Badge' },
                { count: 25, reward: '👑 VIP Status' },
                { count: 50, reward: '⚡ Premium Features' }
            ];
            
            let text = `🎁 Your Rewards\n\n`;
            text += `Friends invited: ${count}\n\n`;
            text += `Reward Levels:\n`;
            
            rewards.forEach(level => {
                const achieved = count >= level.count;
                text += `${achieved ? '✅' : '○'} ${level.count} friends: ${level.reward}\n`;
            });
            
            if (count === 0) {
                text += `\nStart inviting friends to earn rewards!`;
            }
            
            ctx.editMessageText(text, {
                reply_markup: {
                    inline_keyboard: [
                        [{ text: '🔗 Get Referral Link', callback_data: 'get_ref_link' }],
                        [{ text: '📊 Leaderboard', callback_data: 'referral_leaderboard' }]
                    ]
                }
            });
        });
    });
    
    bot.action('get_ref_link', (ctx) => {
        const userId = ctx.from.id;
        const refLink = `https://t.me/${ctx.botInfo.username}?start=ref_${userId}`;
        
        ctx.answerCbQuery('Link copied to message!');
        ctx.reply(`Your referral link:\n${refLink}`);
    });
    
    bot.action('referral_leaderboard', async (ctx) => {
        const users = await new Promise((resolve) => {
            dbs.users.find({}, (err, docs) => resolve(docs || []));
        });
        
        const referralCounts = {};
        users.forEach(user => {
            if (user.referred_by) {
                referralCounts[user.referred_by] = (referralCounts[user.referred_by] || 0) + 1;
            }
        });
        
        const sorted = Object.entries(referralCounts)
            .sort((a, b) => b[1] - a[1])
            .slice(0, 10);
        
        let text = '🏆 Referral Leaderboard\n\n';
        
        if (sorted.length === 0) {
            text += 'No referrals yet. Be the first!';
        } else {
            sorted.forEach(([userId, count], index) => {
                const user = users.find(u => u.user_id.toString() === userId);
                const name = user ? user.first_name : `User ${userId}`;
                const medal = index === 0 ? '🥇' : index === 1 ? '🥈' : index === 2 ? '🥉' : '🏅';
                
                text += `${medal} ${index + 1}. ${name}: ${count} friends\n`;
            });
        }
        
        ctx.editMessageText(text, {
            reply_markup: {
                inline_keyboard: [
                    [{ text: '🔙 Back', callback_data: 'check_rewards' }]
                ]
            }
        });
    });
};
