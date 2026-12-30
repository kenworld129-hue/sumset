package sumset.web.service;

// 指定されたIDの取引がない時に投げる（画面からは起こり得ない、urlやテストコードで起きうる）。
public class TransactionNotFoundException extends RuntimeException {
    public TransactionNotFoundException(Long transactionId) {
        super("取引が無い: " + transactionId);
    }
}
