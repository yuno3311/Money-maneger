package com.yunk.app.moneymanger;

public class Transaction {
    private String id;
    private String type;
    private String amount;
    private String description;
    private String date;

    public Transaction(String id, String type, String amount, String description, String date) {
        this.id = id;
        this.type = type;
        this.amount = amount;
        this.description = description;
        this.date = date;
    }

    public String getId() { return id; }
    public String getType() { return type; }
    public String getAmount() { return amount; }
    public String getDescription() { return description; }
    public String getDate() { return date; }
    
    // Utility to get formatted amount
    public String getFormattedAmount() {
        try {
            java.math.BigDecimal amt = new java.math.BigDecimal(amount);
            java.text.DecimalFormat df = new java.text.DecimalFormat("#,###");
            return df.format(amt) + " ₩";
        } catch (Exception e) {
            return amount + " ₩";
        }
    }
}