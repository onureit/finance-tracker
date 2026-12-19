package olzhas.nurseit.spring.services.impl;

import olzhas.nurseit.spring.entities.Account;
import olzhas.nurseit.spring.entities.Transaction;
import olzhas.nurseit.spring.entities.TransactionType;
import olzhas.nurseit.spring.repositories.AccountRepository;
import olzhas.nurseit.spring.repositories.TransactionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class InsightServiceImplTest {

    @Test
    void asksForStockIdeasWithCalculatedGainsWhenMoneyIsLeft() {
        String prompt = promptFor(transaction(TransactionType.INCOME, 500_000),
                transaction(TransactionType.EXPENSE, 300_000));

        // 200,000 left, half of it invested; 8% a year for 5 years = 146,933
        assertThat(prompt).contains("stocks", "Money left: 200000 KZT", "Amount to invest: 100000 KZT",
                "After 1 year at +8%: 108000 KZT (gain 8000 KZT)",
                "After 5 years at +8% a year: 146933 KZT (gain 46933 KZT)",
                "After a bad year at -20%: 80000 KZT (loss 20000 KZT)");
    }

    @Test
    void doesNotSuggestStocksWhenNoMoneyIsLeft() {
        String prompt = promptFor(transaction(TransactionType.INCOME, 100_000),
                transaction(TransactionType.EXPENSE, 100_000));

        assertThat(prompt).contains("Do not suggest investing").doesNotContain("Amount to invest");
    }

    // The fake AI service returns the prompt it was given, so the test can read it.
    private String promptFor(Transaction... transactions) {
        Account account = new Account();
        AccountRepository accounts = mock(AccountRepository.class);
        TransactionRepository repository = mock(TransactionRepository.class);
        when(accounts.findByUsername("demo")).thenReturn(Optional.of(account));
        when(repository.findByAccountId(account.getId())).thenReturn(List.of(transactions));
        return new InsightServiceImpl(repository, accounts, prompt -> prompt).getInsights("demo");
    }

    private Transaction transaction(TransactionType type, long amount) {
        Transaction transaction = new Transaction();
        transaction.setType(type);
        transaction.setAmount(BigDecimal.valueOf(amount));
        return transaction;
    }
}
