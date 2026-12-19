package olzhas.nurseit.spring.services.impl;

import olzhas.nurseit.spring.entities.Account;
import olzhas.nurseit.spring.entities.Transaction;
import olzhas.nurseit.spring.entities.TransactionType;
import olzhas.nurseit.spring.repositories.AccountRepository;
import olzhas.nurseit.spring.repositories.TransactionRepository;
import olzhas.nurseit.spring.services.AiService;
import olzhas.nurseit.spring.services.InsightService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;

@Service
public class InsightServiceImpl implements InsightService {

    // Assumptions behind the investment examples, not forecasts.
    private static final double INVESTED_SHARE = 0.5;
    private static final double YEARLY_GROWTH = 0.08;
    private static final double BAD_YEAR_LOSS = 0.20;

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
            Return only a numbered list, one item per line, with no introduction or closing text.
            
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

        sb.append(buildInvestmentInstructions(transactions));
        return sb.toString();
    }

    // The gains are calculated here because language models are unreliable at arithmetic.
    private String buildInvestmentInstructions(List<Transaction> transactions) {
        double moneyLeft = transactions.stream()
                .mapToDouble(t -> t.getType() == TransactionType.INCOME
                        ? t.getAmount().doubleValue() : -t.getAmount().doubleValue())
                .sum();

        if (moneyLeft <= 0) {
            return """

                    No money is left after expenses. Do not suggest investing.
                    Add one item on how to free up money first.
                    """;
        }

        double invested = moneyLeft * INVESTED_SHARE;
        double oneYear = invested * (1 + YEARLY_GROWTH);
        double fiveYears = invested * Math.pow(1 + YEARLY_GROWTH, 5);
        double badYear = invested * (1 - BAD_YEAR_LOSS);

        return String.format(Locale.ROOT, """

                Money left: %.0f KZT
                Amount to invest: %.0f KZT (the rest stays as an emergency fund)
                After 1 year at +%.0f%%: %.0f KZT (gain %.0f KZT)
                After 5 years at +%.0f%% a year: %.0f KZT (gain %.0f KZT)
                After a bad year at -%.0f%%: %.0f KZT (loss %.0f KZT)

                After the spending insights, add 3 items about using the money left to buy stocks:
                - Where to invest: broad index funds (ETFs) first, then 2-3 well-known companies as examples, and why.
                - Potential gain: use only the figures above, and say they are an assumption, not a forecast.
                - Risk: use the bad-year figure above, and say that returns are not guaranteed.
                Do not state current stock prices or recent performance, because you have no live market data.
                """,
                moneyLeft, invested,
                YEARLY_GROWTH * 100, oneYear, oneYear - invested,
                YEARLY_GROWTH * 100, fiveYears, fiveYears - invested,
                BAD_YEAR_LOSS * 100, badYear, invested - badYear);
    }
}