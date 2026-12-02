package com.questdsa.service.battle;

import com.questdsa.entity.User;
import com.questdsa.entity.XpTransactionType;
import com.questdsa.entity.battle.Battle;
import com.questdsa.entity.battle.BattleReward;
import com.questdsa.repository.battle.BattleRewardRepository;
import com.questdsa.service.GamificationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BattleRewardService {

    private final BattleRewardRepository battleRewardRepository;
    private final GamificationService gamificationService;

    @Autowired
    public BattleRewardService(BattleRewardRepository battleRewardRepository,
                               GamificationService gamificationService) {
        this.battleRewardRepository = battleRewardRepository;
        this.gamificationService = gamificationService;
    }

    @Transactional
    public int awardBattleXp(Battle battle, User user, boolean isWinner, boolean isDraw) {
        int xp = 25; // Base participation XP
        String outcome = "participation";
        if (isWinner) {
            xp = 75; // 25 participation + 50 winner bonus
            outcome = "victory";
        } else if (isDraw) {
            xp = 40; // 25 participation + 15 draw bonus
            outcome = "draw";
        }

        String dedupKey = "battle-" + battle.getId() + "-user-" + user.getId();
        if (battleRewardRepository.existsByIdempotencyKey(dedupKey)) {
            return 0; // Already awarded idempotently
        }

        BattleReward reward = new BattleReward();
        reward.setBattle(battle);
        reward.setUser(user);
        reward.setXpAmount(xp);
        reward.setRewardType("BATTLE_" + outcome.toUpperCase());
        reward.setIdempotencyKey(dedupKey);
        battleRewardRepository.save(reward);

        // Award XP into unified gamification system
        String desc = "Code Battle #" + battle.getBattleCode().substring(0, 8) + " " + outcome;
        gamificationService.awardXp(user.getId(), XpTransactionType.BATTLE, xp, desc, null, null, dedupKey);

        return xp;
    }
}
