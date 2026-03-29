package olzhas.nurseit.spring.services.impl;

import olzhas.nurseit.spring.entities.Account;
import olzhas.nurseit.spring.entities.Transaction;
import olzhas.nurseit.spring.repositories.AccountRepository;
import olzhas.nurseit.spring.repositories.TransactionRepository;
import olzhas.nurseit.spring.services.AiService;
import olzhas.nurseit.spring.services.InsightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class InsightServiceImpl implements InsightService {

    private final TransactionRepository transactionRepository;
    private final AccountRepository accountRepository;
    private final AiService aiService;

    @Autowired
    public InsightServiceImpl(TransactionRepository transactionRepository,
                          AccountRepository accountRepository,
                          AiService aiService) {
        this.transactionRepository = transactionRepository;
        this.accountRepository = accountRepository;
        this.aiService = aiService;
    }

    public String getInsights(String username) {
        Account account = accountRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("Account not found"));

        List<Transaction> transactions = transactionRepository
                .findByAccountId(account.getId());

        if (transactions.isEmpty()) {
            return "Add some transactions first to get insights.";
        }

        String prompt = buildPrompt(transactions);
        return aiService.getInsights(prompt);
    }

    private String buildPrompt(List<Transaction> transactions) {
        StringBuilder sb = new StringBuilder();
        sb.append("""
            You are a personal finance advisor. Analyze these transactions 
            and provide 3-4 short, practical insights about spending habits.
            Currency is KZT (Kazakhstani Tenge).
            Be specific and actionable. Keep each insight to 1-2 sentences.
            
            Transactions:
            """);

        for (Transaction t : transactions) {
            sb.append(String.format("- %s: %.0f KZT - %s (%s)%n",
                    t.getType(),
                    t.getAmount().doubleValue(),
                    t.getDescription() != null ? t.getDescription() : "no description",
                    t.getCreatedAt() != null ? t.getCreatedAt().toLocalDate() : "unknown date"
            ));
        }

        return sb.toString();
    }
}